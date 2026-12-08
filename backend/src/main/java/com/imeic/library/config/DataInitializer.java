package com.imeic.library.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.imeic.library.entity.Book;
import com.imeic.library.entity.BorrowRecord;
import com.imeic.library.entity.SysUserRole;
import com.imeic.library.entity.User;
import com.imeic.library.mapper.BookMapper;
import com.imeic.library.mapper.BorrowRecordMapper;
import com.imeic.library.mapper.SysUserRoleMapper;
import com.imeic.library.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * 演示数据初始化器：
 * 1. 启动时确保演示账号存在（BCrypt 实时编码，避免 SQL 硬编码哈希），并同步 RBAC 用户-角色关联；
 * 2. 首次启动（借阅记录为空）时灌入历史借阅演示数据，保证 Dashboard / 报表有真实图形。
 * 可通过 app.init-demo-accounts=false 关闭账号初始化。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final SysUserRoleMapper sysUserRoleMapper;
    private final BorrowRecordMapper borrowRecordMapper;
    private final BookMapper bookMapper;

    @Value("${app.init-demo-accounts:true}")
    private boolean initDemoAccounts;

    @Value("${app.init-seed-books:true}")
    private boolean initSeedBooks;

    /** 种子图书清单：书名, 作者, 出版社, 分类, ISBN, 定价, 库存；ISBN 留空由系统随机生成。 */
    private static final List<String[]> SEED_BOOKS = List.of(
            // 文学小说
            new String[]{"仲夏夜之梦", "莎士比亚", "人民文学出版社", "文学小说", "", "25.00", "5"},
            new String[]{"威尼斯商人", "莎士比亚", "人民文学出版社", "文学小说", "", "25.00", "5"},
            new String[]{"皆大欢喜", "莎士比亚", "人民文学出版社", "文学小说", "", "25.00", "5"},
            new String[]{"第十二夜", "莎士比亚", "人民文学出版社", "文学小说", "", "25.00", "5"},
            new String[]{"哈姆雷特", "莎士比亚", "人民文学出版社", "文学小说", "", "28.00", "5"},
            new String[]{"奥赛罗", "莎士比亚", "人民文学出版社", "文学小说", "", "28.00", "5"},
            new String[]{"李尔王", "莎士比亚", "人民文学出版社", "文学小说", "", "28.00", "5"},
            new String[]{"麦克白", "莎士比亚", "人民文学出版社", "文学小说", "", "28.00", "5"},
            new String[]{"狼图腾", "姜戎", "长江文艺出版社", "文学小说", "9787535476890", "39.80", "5"},
            new String[]{"白牙", "【美】杰克·伦敦", "海燕出版社", "文学小说", "9787535025609", "12.00", "5"},
            new String[]{"活着", "余华", "作家出版社", "文学小说", "9787506365437", "20.00", "5"},
            new String[]{"平凡的世界（全三册）", "路遥", "北京十月文艺出版社", "文学小说", "9787530216781", "108.00", "5"},
            new String[]{"围城", "钱钟书", "人民文学出版社", "文学小说", "9787020127894", "36.00", "5"},
            new String[]{"悲惨世界（全三册）", "【法】维克多·雨果", "商务印书馆", "文学小说", "9787100185769", "138.00", "5"},
            new String[]{"白鹿原", "陈忠实", "人民文学出版社", "文学小说", "9787020045709", "30.00", "5"},
            new String[]{"百年孤独", "【哥伦比亚】加西亚·马尔克斯", "南海出版公司", "文学小说", "9787544291170", "55.00", "5"},
            new String[]{"1984", "【英】乔治·奥威尔", "北京十月文艺出版社", "文学小说", "9787530210291", "28.00", "5"},
            new String[]{"依偎", "丁捷", "江苏文艺出版社", "文学小说", "9787539967653", "28.00", "5"},
            // 医药卫生
            new String[]{"本草纲目（金陵版排印本·全3册）", "【明】李时珍", "人民卫生出版社", "医药卫生", "9787117265713", "298.00", "5"},
            // 红色经典
            new String[]{"红岩", "罗广斌 杨益言", "中国青年出版社", "红色经典", "9787500601593", "39.00", "5"},
            new String[]{"青春之歌", "杨沫", "人民文学出版社", "红色经典", "", "36.00", "5"},
            new String[]{"林海雪原", "曲波", "人民文学出版社", "红色经典", "", "35.00", "5"},
            new String[]{"红旗谱", "梁斌", "人民文学出版社", "红色经典", "", "32.00", "5"},
            new String[]{"保卫延安", "杜鹏程", "人民文学出版社", "红色经典", "", "30.00", "5"},
            new String[]{"红日", "吴强", "人民文学出版社", "红色经典", "", "34.00", "5"},
            new String[]{"创业史", "柳青", "中国青年出版社", "红色经典", "", "30.00", "5"},
            new String[]{"钢铁是怎样炼成的", "【苏】奥斯特洛夫斯基", "人民文学出版社", "红色经典", "", "38.00", "5"},
            new String[]{"追问", "丁捷", "中共中央党校出版社", "红色经典", "9787503560620", "42.00", "5"},
            new String[]{"初心", "丁捷", "中共中央党校出版社", "红色经典", "9787503563331", "48.00", "5"},
            // 经史子集
            new String[]{"史记（修订平装本·全十册）", "【汉】司马迁", "中华书局", "经史子集", "9787101103144", "380.00", "5"},
            new String[]{"论语", "孔子及弟子", "中华书局", "经史子集", "", "22.00", "5"},
            new String[]{"道德经", "【春秋】老子", "中华书局", "经史子集", "", "18.00", "5"},
            new String[]{"红楼梦", "曹雪芹", "人民文学出版社", "经史子集", "", "59.70", "5"},
            new String[]{"三国演义", "罗贯中", "人民文学出版社", "经史子集", "", "59.70", "5"},
            new String[]{"水浒传", "施耐庵", "人民文学出版社", "经史子集", "", "59.70", "5"},
            new String[]{"西游记", "吴承恩", "人民文学出版社", "经史子集", "", "59.70", "5"},
            new String[]{"唐诗三百首", "【清】蘅塘退士", "中华书局", "经史子集", "", "20.00", "5"},
            new String[]{"古文观止", "【清】吴楚材 吴调侯", "中华书局", "经史子集", "", "45.00", "5"},
            // 计算机/IT
            new String[]{"深入理解计算机系统", "【美】Randal E. Bryant", "机械工业出版社", "计算机/IT", "", "139.00", "5"},
            new String[]{"Java 核心技术 卷一", "【美】Cay S. Horstmann", "机械工业出版社", "计算机/IT", "", "119.00", "5"},
            // 历史地理
            new String[]{"明朝那些事儿（全七册）", "当年明月", "北京联合出版公司", "历史地理", "", "168.00", "5"},
            new String[]{"全球通史", "【美】斯塔夫里阿诺斯", "北京大学出版社", "历史地理", "", "108.00", "5"},
            // 自然科学
            new String[]{"时间简史", "【英】史蒂芬·霍金", "湖南科学技术出版社", "自然科学", "", "45.00", "5"},
            new String[]{"物种起源", "【英】达尔文", "商务印书馆", "自然科学", "", "38.00", "5"},
            // 经济管理
            new String[]{"经济学原理", "【美】曼昆", "北京大学出版社", "经济管理", "", "128.00", "5"},
            new String[]{"管理学", "【美】斯蒂芬·罗宾斯", "中国人民大学出版社", "经济管理", "", "69.00", "5"}
    );

    private final Random isbnRandom = new Random();

    /** username, realName, role, phone, email, department */
    private static final List<String[]> DEMO_ACCOUNTS = List.of(
            new String[]{"admin", "系统管理员", "ADMIN", "13800000001", "admin@library.com", "信息部"},
            new String[]{"librarian", "图书管理员", "LIBRARIAN", "13800000002", "lib@library.com", "流通部"},
            new String[]{"finance", "财务人员", "FINANCE", "13800000006", "finance@library.com", "财务部"},
            new String[]{"reader", "普通读者", "READER", "13800000003", "reader@library.com", "读者"}
    );

    @Override
    public void run(String... args) {
        if (initDemoAccounts) {
            initAccounts();
        }
        if (initSeedBooks) {
            seedBooks();
        }
        seedDemoBorrowRecords();
    }

    private void initAccounts() {
        for (String[] acc : DEMO_ACCOUNTS) {
            String username = acc[0];
            User user = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getUsername, username));
            if (user == null) {
                User newUser = new User();
                newUser.setUsername(username);
                newUser.setUsernameActive(username);
                newUser.setPassword(passwordEncoder.encode("123456"));
                newUser.setRealName(acc[1]);
                newUser.setRole(acc[2]);
                newUser.setPhone(acc[3]);
                newUser.setEmail(acc[4]);
                newUser.setDepartment(acc[5]);
                newUser.setStatus(1);
                newUser.setCreateTime(LocalDateTime.now());
                userMapper.insert(newUser);
                user = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getUsername, username));
                log.info("已创建演示账号: {} ({})", username, acc[2]);
            } else {
                boolean needUpdate = false;
                if (!passwordEncoder.matches("123456", user.getPassword()) || user.getUsernameActive() == null) {
                    user.setPassword(passwordEncoder.encode("123456"));
                    if (user.getUsernameActive() == null) {
                        user.setUsernameActive(username);
                    }
                    needUpdate = true;
                }
                if (!StringUtils.hasText(user.getRealName())) { user.setRealName(acc[1]); needUpdate = true; }
                if (!StringUtils.hasText(user.getDepartment())) { user.setDepartment(acc[5]); needUpdate = true; }
                if (!StringUtils.hasText(user.getPhone())) { user.setPhone(acc[3]); needUpdate = true; }
                if (!StringUtils.hasText(user.getEmail())) { user.setEmail(acc[4]); needUpdate = true; }
                if (needUpdate) {
                    userMapper.updateById(user);
                    log.info("已同步演示账号: {}", username);
                }
            }
            bindRole(user.getId(), acc[2]);
        }
    }

    /** 幂等绑定用户-角色关联；已存在则跳过。 */
    private void bindRole(Long userId, String roleCode) {
        Long exists = sysUserRoleMapper.selectCount(new LambdaQueryWrapper<SysUserRole>()
                .eq(SysUserRole::getUserId, userId)
                .eq(SysUserRole::getRoleCode, roleCode));
        if (exists != null && exists > 0) {
            return;
        }
        SysUserRole userRole = new SysUserRole();
        userRole.setUserId(userId);
        userRole.setRoleCode(roleCode);
        userRole.setCreateTime(LocalDateTime.now());
        sysUserRoleMapper.insert(userRole);
    }

    /** 幂等灌入种子图书：ISBN 非空按 ISBN 查重，否则按书名+作者查重；已存在则跳过。 */
    private void seedBooks() {
        int added = 0;
        for (String[] row : SEED_BOOKS) {
            String bookname = row[0];
            String author = row[1];
            String publish = row[2];
            String category = row[3];
            String isbn = row[4];
            BigDecimal price = parsePrice(row[5]);
            int stock = parseInt(row[6]);

            boolean exists;
            if (StringUtils.hasText(isbn)) {
                Long cnt = bookMapper.selectCount(new LambdaQueryWrapper<Book>().eq(Book::getIsbn, isbn));
                exists = cnt != null && cnt > 0;
            } else {
                Long cnt = bookMapper.selectCount(new LambdaQueryWrapper<Book>()
                        .eq(Book::getBookname, bookname).eq(Book::getAuthor, author));
                exists = cnt != null && cnt > 0;
            }
            if (exists) {
                continue;
            }

            Book book = new Book();
            book.setBookname(bookname);
            book.setAuthor(author);
            book.setPublish(publish);
            book.setCategory(category);
            book.setIsbn(StringUtils.hasText(isbn) ? isbn : randomIsbn());
            book.setPrice(price);
            book.setStock(stock);
            book.setPic("");
            book.setDate(LocalDate.now());
            book.setStatus("AVAILABLE");
            book.setCreateTime(LocalDateTime.now());
            bookMapper.insert(book);
            added++;
        }
        if (added > 0) {
            log.info("已初始化种子图书 {} 册", added);
        }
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

    /** 首次启动（借阅记录为空）时灌入演示历史借阅；已有数据则不重复灌入。 */
    private void seedDemoBorrowRecords() {
        Long existing = borrowRecordMapper.selectCount(null);
        if (existing != null && existing > 0) {
            return;
        }
        User reader = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getUsername, "reader"));
        if (reader == null) {
            return;
        }
        List<Book> books = bookMapper.selectList(null);
        if (books.isEmpty()) {
            return;
        }

        LocalDate today = LocalDate.now();
        List<BorrowRecord> seed = new ArrayList<>();
        int bookIdx = 0;

        // 过去三个月，每月 10 条已归还记录（部分逾期归还）
        for (int m = 2; m >= 0; m--) {
            LocalDate month = today.minusMonths(m);
            for (int i = 0; i < 10; i++) {
                int day = Math.min(3 + i * 3, month.lengthOfMonth());
                LocalDate borrowDate = month.withDayOfMonth(day);
                LocalDate dueDate = borrowDate.plusDays(30);
                boolean overdueReturn = (i == 3 || i == 6);
                LocalDate returnDate = overdueReturn ? dueDate.plusDays(6) : borrowDate.plusDays(7 + i);

                BorrowRecord rec = new BorrowRecord();
                rec.setUserId(reader.getId());
                rec.setBookId(books.get(bookIdx % books.size()).getId());
                bookIdx++;
                rec.setBorrowDate(borrowDate);
                rec.setDueDate(dueDate);
                rec.setReturnDate(returnDate);
                rec.setStatus(overdueReturn ? "OVERDUE_RETURNED" : "RETURNED");
                rec.setActive(null);
                rec.setRenewCount(0);
                rec.setOverdueFee(overdueReturn ? new BigDecimal("0.60") : BigDecimal.ZERO);
                rec.setFeeStatus(overdueReturn ? "PAID" : "PAID");
                rec.setCreateTime(borrowDate.atStartOfDay());
                seed.add(rec);
            }
        }

        // 1 条逾期未还（在借，产生未缴逾期费）
        Integer overdueBookId = books.get(bookIdx % books.size()).getId();
        BorrowRecord overdue = new BorrowRecord();
        overdue.setUserId(reader.getId());
        overdue.setBookId(overdueBookId);
        LocalDate odBorrow = today.minusDays(35);
        overdue.setBorrowDate(odBorrow);
        overdue.setDueDate(odBorrow.plusDays(30));
        overdue.setReturnDate(null);
        overdue.setStatus("OVERDUE");
        overdue.setActive(1);
        overdue.setRenewCount(0);
        overdue.setOverdueFee(new BigDecimal("0.50"));
        overdue.setFeeStatus("UNPAID");
        overdue.setCreateTime(odBorrow.atStartOfDay());
        seed.add(overdue);

        // 1 条正常在借
        Integer borrowedBookId = books.get((bookIdx + 1) % books.size()).getId();
        BorrowRecord borrowed = new BorrowRecord();
        borrowed.setUserId(reader.getId());
        borrowed.setBookId(borrowedBookId);
        LocalDate bBorrow = today.minusDays(2);
        borrowed.setBorrowDate(bBorrow);
        borrowed.setDueDate(bBorrow.plusDays(30));
        borrowed.setReturnDate(null);
        borrowed.setStatus("BORROWED");
        borrowed.setActive(1);
        borrowed.setRenewCount(0);
        borrowed.setOverdueFee(BigDecimal.ZERO);
        borrowed.setFeeStatus("UNPAID");
        borrowed.setCreateTime(bBorrow.atStartOfDay());
        seed.add(borrowed);

        for (BorrowRecord rec : seed) {
            borrowRecordMapper.insert(rec);
        }

        // 在借/逾期两条联动扣减对应图书库存；历史已归还记录不占用库存，无需处理。
        deductOneStock(overdueBookId);
        deductOneStock(borrowedBookId);

        log.info("已灌入演示借阅记录 {} 条，在借扣减库存 2 册", seed.size());
    }

    /**
     * 单册库存扣减：仅当现存库存 > 0 时减 1，避免出现负库存；库存缺失或已为 0 时保持不动。
     */
    private void deductOneStock(Integer bookId) {
        if (bookId == null) {
            return;
        }
        Book book = bookMapper.selectById(bookId);
        if (book == null) {
            log.warn("扣减库存跳过：图书 {} 不存在", bookId);
            return;
        }
        Integer stock = book.getStock();
        if (stock == null || stock <= 0) {
            log.warn("扣减库存跳过：图书 {} 库存为 {}", bookId, stock);
            return;
        }
        book.setStock(stock - 1);
        bookMapper.updateById(book);
    }
}
