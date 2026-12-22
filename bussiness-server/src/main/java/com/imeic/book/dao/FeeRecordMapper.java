package com.imeic.book.dao;

import com.imeic.book.entity.FeeRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 费用明细 Mapper */
@Mapper
public interface FeeRecordMapper {

    List<FeeRecord> selectMine(@Param("userId") Long userId);

    List<FeeRecord> selectAll();

    FeeRecord selectById(@Param("id") Long id);

    FeeRecord selectUnpaidByBorrow(@Param("borrowRecordId") Long borrowRecordId);

    List<FeeRecord> selectByBorrow(@Param("borrowRecordId") Long borrowRecordId);

    void insert(FeeRecord record);

    void update(FeeRecord record);

    Long countUnpaidByUser(@Param("userId") Long userId);

    Long countUnpaidByBorrow(@Param("borrowRecordId") Long borrowRecordId);
}
