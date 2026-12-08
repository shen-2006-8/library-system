-- =====================================================================
-- 图书分类归一化脚本（可重复执行，幂等）
-- 口径：继续使用 bookinfo.category 字符串字段，不建分类表、不加外键。
-- 作用：把历史遗留的旧分类别名、单字母码、空值统一映射到前端新字典。
-- 新字典（9 类）：计算机/IT、文学小说、历史地理、医药卫生、红色经典、
--                 经史子集、自然科学、经济管理、其他
-- 说明：已是规范名称的记录保持不变；未识别的旧值统一归入“其他”。
-- =====================================================================

UPDATE bookinfo
SET category = CASE
    -- 空值 / NULL 归入其他
    WHEN category IS NULL OR TRIM(category) = '' THEN '其他'

    -- 已是规范名称，保持不变
    WHEN category IN ('计算机/IT', '文学小说', '历史地理', '医药卫生', '红色经典',
                      '经史子集', '自然科学', '经济管理', '其他') THEN category

    -- 历史旧别名 / 字母码 → 规范分类
    WHEN category IN ('TP', '计算机', '计算机技术') THEN '计算机/IT'
    WHEN category IN ('医学', 'R', '医药') THEN '医药卫生'
    WHEN category IN ('思政政治', '思想政治', '红色', '革命', '党史') THEN '红色经典'
    WHEN category IN ('文学', '小说', 'I') THEN '文学小说'
    WHEN category IN ('历史', '地理', 'K') THEN '历史地理'
    WHEN category IN ('经济', '管理', 'F') THEN '经济管理'
    WHEN category IN ('N', 'O', 'U', '工业技术', '交通运输', '自然', '科学') THEN '自然科学'

    -- 旧教育/体育/心理/劳动/创业类（新字典无对应类目）归入其他
    WHEN category IN ('体育健康', '体育', '教育', '教育体育', '创新创业', '劳动教育',
                      '心理教育', 'G', 'H', 'B', 'E', 'D', 'J') THEN '其他'

    -- 其余未识别值一律归入其他
    ELSE '其他'
END;

-- 校验：执行后应只出现新字典中的 9 个分类
-- SELECT category, COUNT(*) FROM bookinfo GROUP BY category ORDER BY COUNT(*) DESC;
