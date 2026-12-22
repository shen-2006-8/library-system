package com.imeic.book.config;

import com.alibaba.druid.pool.DruidDataSource;
import com.github.pagehelper.PageInterceptor;
import org.mybatis.spring.SqlSessionFactoryBean;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;
import org.springframework.core.env.Environment;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;

import javax.sql.DataSource;
import java.util.Properties;

/**
 * Spring 核心配置类（替代 applicationContext.xml）
 * 前后端不分离版：数据源改为 Druid 直连，不再依赖服务器的 JNDI
 *
 * 数据库连接取值优先级（高 → 低）：
 *   1. 环境变量 DB_URL / DB_USERNAME / DB_PASSWORD（Render 控制台注入）
 *   2. classpath:jdbc-local.properties（本机开发用，已加入 .gitignore，不进 Git）
 *   3. classpath:jdbc.properties（提交到 Git 的默认值，不含密码）
 */
@Configuration // 标记此类为Spring配置类，替代传统的XML配置文件
// 注意顺序：jdbc-local.properties 放在前面，同名 key 时它优先（本机开发覆盖默认值）
@PropertySource(value = {
        "classpath:jdbc-local.properties",
        "classpath:jdbc.properties"
}, ignoreResourceNotFound = true)
// 组件扫描：排除 Controller（由 SpringMVC 单独扫描）
@ComponentScan(basePackages = "com.imeic.book", // 扫描指定包下的所有组件
        excludeFilters = @ComponentScan.Filter(org.springframework.stereotype.Controller.class)) // 排除Controller注解标记的类
// 扫描 Mapper 接口
@MapperScan("com.imeic.book.dao") // 扫描指定包下的MyBatis Mapper接口
// 开启注解事务
@EnableTransactionManagement // 启用Spring的注解式事务管理
public class SpringConfig {

    @Value("${jdbc.driver}") // 从配置文件中获取驱动类名
    private String driverClassName;

    @Value("${jdbc.url}") // 从配置文件中获取数据库连接URL
    private String url;

    @Value("${jdbc.username}") // 从配置文件中获取数据库用户名
    private String username;

    @Value("${jdbc.password}") // 从配置文件中获取数据库密码
    private String password;

    /** 环境变量入口：Render / Docker 里设置的变量会在这里被读到 */
    private final Environment environment;

    public SpringConfig(Environment environment) {
        this.environment = environment;
    }

    /**
     * 环境变量优先，没配就用配置文件里的值
     * @param envKey 环境变量名，如 DB_URL
     * @param fallback 配置文件里的默认值
     * @return 最终使用的值
     */
    private String envOrDefault(String envKey, String fallback) {
        String value = environment.getProperty(envKey);
        if (value == null || value.trim().isEmpty()) {
            return fallback;
        }
        return value.trim();
    }

    /**
     * Druid 数据源配置
     * 本机默认读 classpath:jdbc-local.properties；云端由环境变量覆盖
     * @return 配置好的Druid数据源
     */
    @Bean(destroyMethod = "close") // 声明为Bean，并在销毁时调用close方法
    public DataSource dataSource() {
        // 环境变量（Render）优先，其次本地配置文件
        String finalUrl = envOrDefault("DB_URL", url);
        String finalUsername = envOrDefault("DB_USERNAME", username);
        String finalPassword = envOrDefault("DB_PASSWORD", password);

        DruidDataSource dataSource = new DruidDataSource();
        dataSource.setDriverClassName(driverClassName); // 设置数据库驱动
        dataSource.setUrl(finalUrl); // 设置数据库连接URL
        dataSource.setUsername(finalUsername); // 设置数据库用户名
        dataSource.setPassword(finalPassword); // 设置数据库密码

        // 连接池基本参数：教学项目够用，生产按需调整
        dataSource.setInitialSize(2); // 初始连接数
        dataSource.setMinIdle(2); // 最小空闲连接数
        dataSource.setMaxActive(10); // 最大连接数
        dataSource.setMaxWait(6000); // 获取连接最大等待时间(毫秒)
        // 借出连接前先探活，避免 MySQL 8 小时空闲断连导致第一次请求报错
        dataSource.setValidationQuery("SELECT 1"); // 连接测试查询语句
        dataSource.setTestWhileIdle(true); // 空闲时测试连接
        dataSource.setTestOnBorrow(false); // 借出时不测试连接
        return dataSource;
    }

    /**
     * 配置 SqlSessionFactory
     * 无需修改，自动使用上面的 dataSource()
     * @param dataSource 数据源
     * @return 配置好的SqlSessionFactoryBean
     * @throws Exception 可能抛出的异常
     */
    @Bean
    public SqlSessionFactoryBean sqlSessionFactory(DataSource dataSource) throws Exception {
        SqlSessionFactoryBean factoryBean = new SqlSessionFactoryBean();
        factoryBean.setDataSource(dataSource); // 设置数据源
        factoryBean.setFailFast(false); // 设置启动时不快速失败

        // 配置 MyBatis 全局设置
        org.apache.ibatis.session.Configuration configuration = new org.apache.ibatis.session.Configuration();
        // 数据库下划线字段 → Java 驼峰属性（real_name → realName）
        configuration.setMapUnderscoreToCamelCase(true); // 开启驼峰命名转换

        // 分页插件
        PageInterceptor pageInterceptor = new PageInterceptor();
        Properties properties = new Properties();
        properties.setProperty("helperDialect", "mysql"); // 设置数据库方言为MySQL
        // 页码越界时自动纠正（第 0 页当第 1 页，超出总页数取最后一页）
        properties.setProperty("reasonable", "true"); // 设置合理化分页
        pageInterceptor.setProperties(properties);
        configuration.addInterceptor(pageInterceptor); // 添加分页插件

        factoryBean.setConfiguration(configuration); // 设置MyBatis配置

        // Mapper XML 位置
        PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
        factoryBean.setMapperLocations(resolver.getResources("classpath:**/*Mapper.xml")); // 设置Mapper XML文件位置

        return factoryBean;
    }

    /**
     * 配置事务管理器
     * @param dataSource 数据源
     * @return 配置好的DataSourceTransactionManager
     */
    @Bean
    public DataSourceTransactionManager transactionManager(DataSource dataSource) {
        return new DataSourceTransactionManager(dataSource); // 创建基于数据源的事务管理器
    }
}
