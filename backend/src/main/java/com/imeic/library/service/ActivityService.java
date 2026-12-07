package com.imeic.library.service;

import com.imeic.library.entity.Activity;
import com.imeic.library.entity.ActivityRegistration;
import com.imeic.library.entity.User;

import java.util.List;

/**
 * 读者活动服务：讲座/展览发布、报名、名额控制、取消、签到；并发报名条件扣减名额，不超卖。
 */
public interface ActivityService {

    /** 活动列表（登录用户可见） */
    List<Activity> listAll();

    /** 活动详情 */
    Activity getById(Long id);

    /** 发布活动（馆员/管理员） */
    void create(Activity activity, User currentUser);

    /** 编辑活动（馆员/管理员） */
    void update(Long id, Activity activity);

    /** 取消活动（馆员/管理员） */
    void cancelActivity(Long id);

    /** 报名（登录读者，条件扣减名额防超卖、防重复报名） */
    void register(Long activityId, User currentUser);

    /** 取消报名（本人） */
    void cancelRegistration(Long activityId, User currentUser);

    /** 签到（馆员/管理员登记） */
    void checkIn(Long registrationId, User currentUser);

    /** 我的报名 */
    List<ActivityRegistration> listMine(User currentUser);

    /** 全部报名记录（馆员/管理员） */
    List<ActivityRegistration> listAllRegistrations();
}
