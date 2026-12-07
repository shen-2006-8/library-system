package com.imeic.library.controller;

import com.imeic.library.common.Result;
import com.imeic.library.service.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/**
 * 统计报表接口（只读）。
 * 报表查看：ADMIN / LIBRARIAN / FINANCE；财务对账：ADMIN / FINANCE。
 * 不挂 /admin/** 前缀，避免被路由级 ADMIN 规则拦截新角色。
 */
@RestController
@RequestMapping("/reports")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;

    /** 报表总览 */
    @GetMapping("/overview")
    @PreAuthorize("hasAnyRole('ADMIN','LIBRARIAN','FINANCE')")
    public Result<Map<String, Object>> overview(@RequestParam(required = false) String start,
                                                @RequestParam(required = false) String end,
                                                @RequestParam(required = false, defaultValue = "month") String groupBy) {
        return Result.ok(reportService.overview(start, end, groupBy));
    }

    /** 热门图书 TOP */
    @GetMapping("/top-books")
    @PreAuthorize("hasAnyRole('ADMIN','LIBRARIAN','FINANCE')")
    public Result<List<Map<String, Object>>> topBooks(@RequestParam(required = false) String start,
                                                      @RequestParam(required = false) String end,
                                                      @RequestParam(required = false, defaultValue = "10") int limit) {
        return Result.ok(reportService.topBooks(start, end, limit));
    }

    /** 采购建议清单 */
    @GetMapping("/purchase-suggest")
    @PreAuthorize("hasAnyRole('ADMIN','LIBRARIAN','FINANCE')")
    public Result<List<Map<String, Object>>> purchaseSuggest() {
        return Result.ok(reportService.purchaseSuggest());
    }

    /** 财务对账概览 */
    @GetMapping("/finance/overview")
    @PreAuthorize("hasAnyRole('ADMIN','FINANCE')")
    public Result<Map<String, Object>> financeOverview() {
        return Result.ok(reportService.financeOverview());
    }

    /** 欠费明细 */
    @GetMapping("/finance/unpaid")
    @PreAuthorize("hasAnyRole('ADMIN','FINANCE')")
    public Result<List<Map<String, Object>>> unpaidDetails() {
        return Result.ok(reportService.unpaidDetails());
    }

    /** 一致性校验：报表口径与借阅流水是否一致 */
    @GetMapping("/consistency")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Map<String, Object>> consistency() {
        return Result.ok(reportService.consistencyCheck());
    }

    /** 借阅流水 Excel 导出 */
    @GetMapping("/export/borrow")
    @PreAuthorize("hasAnyRole('ADMIN','LIBRARIAN','FINANCE')")
    public ResponseEntity<byte[]> exportBorrow(@RequestParam(required = false) String start,
                                              @RequestParam(required = false) String end) {
        byte[] bytes = reportService.exportBorrow(start, end);
        return attachment(bytes, "borrow_report.xlsx");
    }

    /** 热门图书 Excel 导出 */
    @GetMapping("/export/top-books")
    @PreAuthorize("hasAnyRole('ADMIN','LIBRARIAN','FINANCE')")
    public ResponseEntity<byte[]> exportTopBooks(@RequestParam(required = false) String start,
                                                 @RequestParam(required = false) String end) {
        byte[] bytes = reportService.exportTopBooks(start, end);
        return attachment(bytes, "top_books_report.xlsx");
    }

    private ResponseEntity<byte[]> attachment(byte[] bytes, String filename) {
        String encoded = URLEncoder.encode(filename, StandardCharsets.UTF_8).replaceAll("\\+", "%20");
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
        headers.set(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + encoded);
        return ResponseEntity.ok().headers(headers).body(bytes);
    }
}
