package com.imeic.library.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.imeic.library.common.BusinessException;
import com.imeic.library.dto.PageResult;
import com.imeic.library.entity.Book;
import com.imeic.library.mapper.BookMapper;
import com.imeic.library.service.BookService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class BookServiceImpl implements BookService {

    private final BookMapper bookMapper;

    @Override
    public PageResult<Book> pageList(Integer current, Integer size, String keyword, String isbn, String category, String role) {
        Page<Book> page = new Page<>(current == null ? 1 : current, size == null ? 10 : size);
        LambdaQueryWrapper<Book> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(Book::getBookname, keyword)
                    .or().like(Book::getAuthor, keyword)
                    .or().like(Book::getIsbn, keyword));
        }
        if (StringUtils.hasText(isbn)) {
            wrapper.like(Book::getIsbn, isbn);
        }
        if (StringUtils.hasText(category)) {
            wrapper.eq(Book::getCategory, category);
        }
        // 读者库存隔离：只能查看可借阅（库存大于 0）的图书
        if ("READER".equals(role)) {
            wrapper.gt(Book::getStock, 0);
        }
        wrapper.orderByDesc(Book::getId);
        IPage<Book> result = bookMapper.selectPage(page, wrapper);
        return PageResult.of(result);
    }

    @Override
    public Book getById(Integer id) {
        Book book = bookMapper.selectById(id);
        if (book == null) {
            throw new BusinessException(404, "图书不存在");
        }
        return book;
    }

    @Override
    public void addBasic(Book book) {
        book.setId(null);
        if (book.getStock() == null) {
            book.setStock(0);
        }
        // 基础信息建档阶段不写价格：价格占位 0，等待财务核价后正式入库
        book.setPrice(BigDecimal.ZERO);
        if (!StringUtils.hasText(book.getPic())) {
            book.setPic("");
        }
        if (!StringUtils.hasText(book.getPublish())) {
            book.setPublish("");
        }
        if (book.getDate() == null) {
            book.setDate(LocalDate.now());
        }
        book.setStatus("PENDING_PRICE");
        book.setCreateTime(LocalDateTime.now());
        bookMapper.insert(book);
    }

    @Override
    public void updateBasic(Book book) {
        if (book.getId() == null || bookMapper.selectById(book.getId()) == null) {
            throw new BusinessException(404, "图书不存在");
        }
        // 字段级隔离（防 Mass Assignment）：基础信息接口只允许改书目信息，
        // 强制剥离价格、库存、状态等敏感字段，请求体夹带也不落库。
        book.setPrice(null);
        book.setStock(null);
        book.setStatus(null);
        bookMapper.updateById(book);
    }

    @Override
    public void updatePrice(Integer id, BigDecimal price) {
        Book book = bookMapper.selectById(id);
        if (book == null) {
            throw new BusinessException(404, "图书不存在");
        }
        if (price == null || price.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException(400, "价格不合法");
        }
        book.setPrice(price.setScale(2, RoundingMode.HALF_UP));
        // 待定价图书录入价格后确认入库
        if ("PENDING_PRICE".equals(book.getStatus())) {
            book.setStatus("AVAILABLE");
        }
        bookMapper.updateById(book);
    }

    @Override
    public void delete(Integer id) {
        bookMapper.deleteById(id);
    }

    private static final String[] CSV_HEADERS =
            {"bookname", "author", "publish", "category", "isbn", "price", "stock"};
    private final Random isbnRandom = new Random();

    @Override
    public Map<String, Object> importCsv(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(400, "上传文件为空");
        }
        // 现有 ISBN 集合（含本次已写入，用于重复后缀兜底）
        Set<String> usedIsbn = new HashSet<>();
        bookMapper.selectList(null).forEach(b -> {
            if (StringUtils.hasText(b.getIsbn())) {
                usedIsbn.add(b.getIsbn().trim());
            }
        });

        List<Map<String, Object>> failList = new ArrayList<>();
        int success = 0;
        int rowNo = 0;
        boolean headerSkipped = false;

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            Map<String, Integer> colIndex = null;
            while ((line = reader.readLine()) != null) {
                rowNo++;
                if (!StringUtils.hasText(line.trim())) {
                    continue;
                }
                String[] cols = splitCsv(line);
                // 首行为表头时按列名定位
                if (!headerSkipped && looksLikeHeader(cols)) {
                    colIndex = mapHeader(cols);
                    headerSkipped = true;
                    continue;
                }
                headerSkipped = true;

                String bookname = clean(colAt(cols, colIndex, "bookname", 0));
                String author = clean(colAt(cols, colIndex, "author", 1));
                String publish = clean(colAt(cols, colIndex, "publish", 2));
                String category = clean(colAt(cols, colIndex, "category", 3));
                String isbn = clean(colAt(cols, colIndex, "isbn", 4));
                String priceText = clean(colAt(cols, colIndex, "price", 5));
                String stockText = clean(colAt(cols, colIndex, "stock", 6));

                if (!StringUtils.hasText(bookname)) {
                    failList.add(fail(rowNo, "(空书名)", "书名为空，跳过"));
                    continue;
                }
                if (!StringUtils.hasText(isbn)) {
                    isbn = randomIsbn();
                }
                isbn = resolveUniqueIsbn(isbn, usedIsbn);

                BigDecimal price = parsePrice(priceText);
                int stock = parseInt(stockText);

                Book book = new Book();
                book.setBookname(bookname);
                book.setAuthor(author);
                book.setPublish(publish);
                book.setCategory(category);
                book.setIsbn(isbn);
                book.setPrice(price);
                book.setStock(stock);
                book.setPic("");
                book.setDate(LocalDate.now());
                // 批量建档同样进入待定价，价格由财务核价后入库
                book.setStatus("PENDING_PRICE");
                book.setCreateTime(LocalDateTime.now());
                bookMapper.insert(book);
                usedIsbn.add(isbn);
                success++;
            }
        } catch (BusinessException be) {
            throw be;
        } catch (Exception e) {
            throw new BusinessException(500, "CSV 解析失败: " + e.getMessage());
        }

        Map<String, Object> result = new HashMap<>();
        result.put("success", success);
        result.put("failCount", failList.size());
        result.put("failList", failList);
        result.put("total", success + failList.size());
        return result;
    }

    private boolean looksLikeHeader(String[] cols) {
        for (String c : cols) {
            if (clean(c).equalsIgnoreCase("bookname")) {
                return true;
            }
        }
        return false;
    }

    private Map<String, Integer> mapHeader(String[] cols) {
        Map<String, Integer> map = new HashMap<>();
        for (int i = 0; i < cols.length; i++) {
            map.put(clean(cols[i]).toLowerCase(), i);
        }
        return map;
    }

    private String colAt(String[] cols, Map<String, Integer> colIndex, String name, int fallback) {
        int idx = colIndex == null ? fallback : colIndex.getOrDefault(name, fallback);
        return idx >= 0 && idx < cols.length ? cols[idx] : "";
    }

    private String clean(String s) {
        if (s == null) {
            return "";
        }
        String t = s.trim();
        if (t.length() >= 2 && t.startsWith("\"") && t.endsWith("\"")) {
            t = t.substring(1, t.length() - 1).trim();
        }
        return t;
    }

    private String[] splitCsv(String line) {
        // 基础 CSV：按逗号分割，保留空字段；引号内逗号本期不做复杂解析
        return line.split(",", -1);
    }

    private String resolveUniqueIsbn(String isbn, Set<String> used) {
        if (!used.contains(isbn)) {
            used.add(isbn);
            return isbn;
        }
        int suffix = 1;
        String candidate;
        do {
            candidate = isbn + "_" + suffix;
            suffix++;
        } while (used.contains(candidate));
        used.add(candidate);
        return candidate;
    }

    private String randomIsbn() {
        StringBuilder sb = new StringBuilder("978");
        for (int i = 0; i < 10; i++) {
            sb.append(isbnRandom.nextInt(10));
        }
        return sb.toString();
    }

    private BigDecimal parsePrice(String text) {
        try {
            return StringUtils.hasText(text)
                    ? new BigDecimal(text.trim()).setScale(2, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO;
        } catch (NumberFormatException e) {
            return BigDecimal.ZERO;
        }
    }

    private int parseInt(String text) {
        try {
            return StringUtils.hasText(text) ? Integer.parseInt(text) : 0;
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private Map<String, Object> fail(int rowNo, String bookname, String reason) {
        Map<String, Object> m = new HashMap<>();
        m.put("row", rowNo);
        m.put("bookname", bookname);
        m.put("reason", reason);
        return m;
    }
}
