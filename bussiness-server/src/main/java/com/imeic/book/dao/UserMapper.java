package com.imeic.book.dao;

import com.imeic.book.entity.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/** 用户 Mapper */
@Mapper
public interface UserMapper {

    /** 按账号查询未删除用户 */
    User selectByUsername(@Param("username") String username);

    User selectById(@Param("id") Long id);

    /** 统计活跃账号名占用（软删用户 username_active 为 NULL，不占用） */
    Long countActiveByUsername(@Param("username") String username);

    void insert(User user);

    void update(User user);

    /** 仅更新基础资料字段（防 Mass Assignment：不改角色/状态/密码） */
    void updateProfile(User user);

    /** 仅更新密码摘要（管理员重置密码专用通道） */
    void updatePassword(User user);

    /** 逻辑删除：置空活跃账号名并标记 deleted=1 */
    void logicDelete(@Param("id") Long id);

    List<User> selectList(@Param("keyword") String keyword, @Param("role") String role);

    Long countAll();

    List<Map<String, Object>> roleDistribution();
}
