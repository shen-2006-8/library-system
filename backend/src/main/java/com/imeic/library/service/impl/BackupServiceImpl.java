package com.imeic.library.service.impl;

import com.imeic.library.common.BusinessException;
import com.imeic.library.service.BackupService;
import com.imeic.library.service.SystemConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 备份实现：优先调用 mysqldump 生成结构+数据导出；mysqldump 不可用时降级为 JDBC 全量 SQL 导出。
 * 备份文件落在配置目录；超出保留份数后清理最旧文件。恢复须由命令行/脚本执行。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BackupServiceImpl implements BackupService {

    private final DataSource dataSource;
    private final SystemConfigService systemConfigService;

    @Value("${spring.datasource.username:root}")
    private String dbUsername;

    @Value("${DB_PASSWORD:}")
    private String dbPassword;

    @Value("${spring.datasource.url:jdbc:mysql://localhost:3306/webdb}")
    private String dbUrl;

    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

    @Override
    public Map<String, Object> triggerBackup() {
        File dir = resolveDir();
        String stamp = LocalDateTime.now().format(TS);
        File file = new File(dir, "webdb_" + stamp + ".sql");

        String method;
        boolean ok = tryMysqldump(file);
        if (ok) {
            method = "mysqldump";
        } else {
            log.warn("[Backup] mysqldump 不可用或失败，降级为 JDBC SQL 导出");
            jdbcExport(file);
            method = "jdbc-sql";
        }
        if (!file.exists() || file.length() == 0) {
            throw new BusinessException(500, "备份生成失败：文件为空");
        }

        pruneOld(dir);
        return describe(file, method);
    }

    @Override
    public List<Map<String, Object>> listBackups() {
        File dir = resolveDir();
        File[] files = dir.listFiles((d, name) -> name.endsWith(".sql"));
        List<Map<String, Object>> result = new ArrayList<>();
        if (files == null) {
            return result;
        }
        Arrays.sort(files, Comparator.comparingLong(File::lastModified).reversed());
        for (File f : files) {
            result.add(describe(f, null));
        }
        return result;
    }

    // ------------------------- 内部实现 -------------------------

    private File resolveDir() {
        String dirName = systemConfigService.getValue("backup.dir", "backup");
        File base = new File(System.getProperty("user.dir"));
        File dir = new File(base, dirName);
        if (!dir.exists() && !dir.mkdirs()) {
            throw new BusinessException(500, "备份目录创建失败: " + dir.getAbsolutePath());
        }
        return dir;
    }

    /** 尝试 mysqldump；返回是否成功。失败不抛异常，交由调用方降级。 */
    private boolean tryMysqldump(File file) {
        String dumpCmd = resolveMysqldump();
        if (dumpCmd == null) {
            return false;
        }
        String dbName = parseDbName();
        List<String> cmd = new ArrayList<>(Arrays.asList(
                dumpCmd,
                "--single-transaction", "--routines", "--triggers",
                "--default-character-set=utf8mb4",
                "-h", "127.0.0.1",
                "-u", dbUsername,
                "-p" + dbPassword,
                dbName));
        try {
            ProcessBuilder pb = new ProcessBuilder(cmd);
            pb.redirectOutput(file);
            Process process = pb.start();
            String err = new String(process.getErrorStream().readAllBytes(), StandardCharsets.UTF_8);
            int code = process.waitFor();
            if (code == 0 && file.exists() && file.length() > 0) {
                return true;
            }
            log.warn("[Backup] mysqldump 退出码 {}，错误输出: {}", code, err.trim());
            return false;
        } catch (Exception e) {
            log.warn("[Backup] mysqldump 执行异常: {}", e.getMessage());
            return false;
        }
    }

    /** 探测 mysqldump 可执行文件：环境变量 > PATH > Windows 常见安装路径。 */
    private String resolveMysqldump() {
        String env = System.getenv("MYSQLDUMP_HOME");
        if (env != null && !env.isBlank()) {
            File f = new File(env, "mysqldump" + (System.getProperty("os.name").toLowerCase().contains("win") ? ".exe" : ""));
            if (f.exists()) {
                return f.getAbsolutePath();
            }
        }
        String pathEnv = System.getenv("PATH");
        if (pathEnv != null) {
            for (String p : pathEnv.split(File.pathSeparator)) {
                File f = new File(p, "mysqldump" + (System.getProperty("os.name").toLowerCase().contains("win") ? ".exe" : ""));
                if (f.exists()) {
                    return f.getAbsolutePath();
                }
            }
        }
        List<String> candidates = Arrays.asList(
                "C:\\Program Files\\MySQL\\MySQL Server 8.0\\bin\\mysqldump.exe",
                "C:\\Program Files\\MySQL\\MySQL Server 8.4\\bin\\mysqldump.exe",
                "/usr/bin/mysqldump", "/usr/local/bin/mysqldump");
        for (String c : candidates) {
            if (new File(c).exists()) {
                return c;
            }
        }
        return null;
    }

    /** JDBC 降级导出：所有表的 DDL + INSERT 数据 SQL。 */
    private void jdbcExport(File file) {
        StringBuilder sb = new StringBuilder();
        sb.append("-- 阶段4 JDBC 降级备份\n-- 生成时间: ").append(LocalDateTime.now()).append("\n\n");
        try (Connection conn = dataSource.getConnection();
             Statement stmt = conn.createStatement()) {
            String catalog = conn.getCatalog();
            DatabaseMetaData meta = conn.getMetaData();
            List<String> tables = new ArrayList<>();
            try (ResultSet rs = meta.getTables(catalog, null, "%", new String[]{"TABLE"})) {
                while (rs.next()) {
                    tables.add(rs.getString("TABLE_NAME"));
                }
            }
            for (String table : tables) {
                try (ResultSet ddl = stmt.executeQuery("SHOW CREATE TABLE `" + table + "`")) {
                    if (ddl.next()) {
                        sb.append("DROP TABLE IF EXISTS `").append(table).append("`;\n");
                        sb.append(ddl.getString("Create Table")).append(";\n\n");
                    }
                }
                try (ResultSet rows = stmt.executeQuery("SELECT * FROM `" + table + "`")) {
                    ResultSetMetaData rsm = rows.getMetaData();
                    int cols = rsm.getColumnCount();
                    while (rows.next()) {
                        sb.append("INSERT INTO `").append(table).append("` VALUES (");
                        for (int i = 1; i <= cols; i++) {
                            if (i > 1) {
                                sb.append(",");
                            }
                            Object v = rows.getObject(i);
                            sb.append(sqlLiteral(v));
                        }
                        sb.append(");\n");
                    }
                }
                sb.append("\n");
            }
            try (FileOutputStream out = new FileOutputStream(file)) {
                out.write(sb.toString().getBytes(StandardCharsets.UTF_8));
            }
        } catch (Exception e) {
            throw new BusinessException(500, "JDBC 备份失败: " + e.getMessage());
        }
    }

    private void pruneOld(File dir) {
        int retention = systemConfigService.getInt("backup.retention.count", 10);
        File[] files = dir.listFiles((d, name) -> name.endsWith(".sql"));
        if (files == null || files.length <= retention) {
            return;
        }
        Arrays.sort(files, Comparator.comparingLong(File::lastModified));
        int excess = files.length - retention;
        for (int i = 0; i < excess; i++) {
            if (files[i].delete()) {
                log.info("[Backup] 清理旧备份: {}", files[i].getName());
            }
        }
    }

    private Map<String, Object> describe(File file, String method) {
        Map<String, Object> map = new HashMap<>();
        map.put("fileName", file.getName());
        map.put("sizeBytes", file.length());
        map.put("method", method);
        map.put("createTime", LocalDateTime.ofInstant(
                java.time.Instant.ofEpochMilli(file.lastModified()),
                java.time.ZoneId.systemDefault()).format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
        return map;
    }

    private String parseDbName() {
        String url = dbUrl == null ? "" : dbUrl;
        // 先去掉查询串（serverTimezone=Asia/Shanghai 内含斜杠，不能用 lastIndexOf('/') 直接定位库名）
        String beforeQuery = url.contains("?") ? url.substring(0, url.indexOf('?')) : url;
        int slash = beforeQuery.lastIndexOf('/');
        if (slash >= 0) {
            String part = beforeQuery.substring(slash + 1);
            if (!part.isBlank()) {
                return part;
            }
        }
        return "webdb";
    }

    private String sqlLiteral(Object v) {
        if (v == null) {
            return "NULL";
        }
        String s = String.valueOf(v).replace("'", "''");
        return "'" + s + "'";
    }
}
