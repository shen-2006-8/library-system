package com.imeic.library.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.imeic.library.entity.Book;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface BookMapper extends BaseMapper<Book> {

    /**
     * 条件扣减库存：仅当库存 > 0 时扣 1，返回影响行数；0 表示库存不足/并发竞争失败。
     */
    @Update("UPDATE bookinfo SET stock = stock - 1 WHERE id = #{id} AND stock > 0")
    int deductStock(Integer id);

    /** 归还回补库存 +1 */
    @Update("UPDATE bookinfo SET stock = stock + 1 WHERE id = #{id}")
    int returnStock(Integer id);
}
