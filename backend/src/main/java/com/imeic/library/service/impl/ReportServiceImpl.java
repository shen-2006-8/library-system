package com.imeic.library.service.impl;

import com.imeic.library.common.BusinessException;
import com.imeic.library.mapper.ReportMapper;
import com.imeic.library.service.ReportService;
import com.imeic.library.service.SystemConfigService;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ReportServiceImpl implements ReportService {

    private final ReportMapper reportMapper;
    private final SystemConfigService systemConfigService;

    private static final Map<String, String> STATUS_LABEL = Map.of(
            "BORROWED", "已借出", "RETURNED", "已归还",
            "OVERDUE", "逾期", "OVERDUE_RETURNED", "逾期归还");

    @Override
    public Map<String, Object> overview(String start, String end, String groupBy) {
        String fmt = "day".equalsIgnoreCase(groupBy) ? "%Y-%m-%d" : "%Y-%m";
        Map<String, Object> result = new HashMap<>();
        result.put("trend", reportMapper.countTrend(start, end, fmt));
        result.put("topBooks", reportMapper.topBooks(start, end, 10));
        result.put("utilizationOverall", reportMapper.utilizationOverall());
        result.put("utilizationByCategory", reportMapper.utilizationByCategory());
        result.put("purchaseSuggest", purchaseSuggest());
        result.put("visits", reportMapper.visitsByDay(start, end));
        return result;
    }

    @Override
    public List<Map<String, Object>> topBooks(String start, String end, int limit) {
        return reportMapper.topBooks(start, end, limit <= 0 ? 10 : limit);
    }

    @Override
    public List<Map<String, Object>> purchaseSuggest() {
        int lowStock = systemConfigService.getInt("purchase.low.stock", 2);
        int minBorrow = systemConfigService.getInt("purchase.min.borrow", 3);
        return reportMapper.purchaseSuggest(lowStock, minBorrow);
    }

    @Override
    public Map<String, Object> financeOverview() {
        return reportMapper.financeOverview();
    }

    @Override
    public List<Map<String, Object>> unpaidDetails() {
        return reportMapper.unpaidDetails();
    }

    @Override
    public byte[] exportBorrow(String start, String end) {
        List<Map<String, Object>> rows = reportMapper.borrowDetailExport(start, end);
        String[] headers = {"编号", "书名", "读者", "借阅日期", "应还日期", "归还日期", "状态", "续借次数", "逾期费(元)", "费用状态"};
        List<List<Object>> data = new ArrayList<>();
        for (Map<String, Object> r : rows) {
            List<Object> row = new ArrayList<>();
            row.add(r.get("id"));
            row.add(r.get("bookname"));
            row.add(r.get("username"));
            row.add(toDate(r.get("borrowDate")));
            row.add(toDate(r.get("dueDate")));
            row.add(toDate(r.get("returnDate")));
            row.add(STATUS_LABEL.getOrDefault(str(r.get("status")), str(r.get("status"))));
            row.add(r.get("renewCount"));
            row.add(toMoney(r.get("overdueFee")));
            row.add(str(r.get("feeStatus")));
            data.add(row);
        }
        return buildXlsx("借阅流水", headers, data);
    }

    @Override
    public byte[] exportTopBooks(String start, String end) {
        List<Map<String, Object>> rows = reportMapper.topBooks(start, end, 50);
        String[] headers = {"图书", "分类", "库存", "借阅次数", "定价(元)"};
        List<List<Object>> data = new ArrayList<>();
        for (Map<String, Object> r : rows) {
            List<Object> row = new ArrayList<>();
            row.add(r.get("bookname"));
            row.add(r.get("category"));
            row.add(r.get("stock"));
            row.add(r.get("borrowCount"));
            row.add(toMoney(r.get("price")));
            data.add(row);
        }
        return buildXlsx("热门图书TOP", headers, data);
    }

    @Override
    public Map<String, Object> consistencyCheck() {
        long flowCount = reportMapper.totalBorrowCount();
        Map<String, Object> overall = reportMapper.utilizationOverall();
        Object reportTotal = overall == null ? null : overall.get("totalBorrow");
        long reportCount = reportTotal == null ? 0 : ((Number) reportTotal).longValue();
        Map<String, Object> result = new HashMap<>();
        result.put("flowCount", flowCount);
        result.put("reportCount", reportCount);
        result.put("consistent", flowCount == reportCount);
        return result;
    }

    // ------------------------- Excel 构建 -------------------------

    private byte[] buildXlsx(String sheetName, String[] headers, List<List<Object>> data) {
        try (XSSFWorkbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet(sheetName);
            Row head = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                Cell cell = head.createCell(i);
                cell.setCellValue(headers[i]);
            }
            for (int r = 0; r < data.size(); r++) {
                Row row = sheet.createRow(r + 1);
                List<Object> cols = data.get(r);
                for (int c = 0; c < cols.size(); c++) {
                    Cell cell = row.createCell(c);
                    Object v = cols.get(c);
                    if (v == null) {
                        cell.setCellValue("");
                    } else if (v instanceof Number) {
                        cell.setCellValue(((Number) v).doubleValue());
                    } else {
                        cell.setCellValue(String.valueOf(v));
                    }
                }
            }
            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
            }
            wb.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new BusinessException(500, "Excel 导出失败: " + e.getMessage());
        }
    }

    private String str(Object v) {
        return v == null ? "" : String.valueOf(v);
    }

    private String toDate(Object v) {
        if (v == null) {
            return "";
        }
        if (v instanceof LocalDate) {
            return ((LocalDate) v).toString();
        }
        return String.valueOf(v);
    }

    private String toMoney(Object v) {
        if (v == null) {
            return "0.00";
        }
        if (v instanceof BigDecimal) {
            return ((BigDecimal) v).setScale(2, RoundingMode.HALF_UP).toPlainString();
        }
        if (v instanceof Number) {
            return BigDecimal.valueOf(((Number) v).doubleValue()).setScale(2, RoundingMode.HALF_UP).toPlainString();
        }
        return String.valueOf(v);
    }
}
