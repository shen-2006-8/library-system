package com.imeic.library.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.imeic.library.common.BusinessException;
import com.imeic.library.entity.Activity;
import com.imeic.library.entity.ActivityRegistration;
import com.imeic.library.entity.User;
import com.imeic.library.mapper.ActivityMapper;
import com.imeic.library.mapper.ActivityRegistrationMapper;
import com.imeic.library.service.ActivityService;
import com.imeic.library.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ActivityServiceImpl implements ActivityService {

    private final ActivityMapper activityMapper;
    private final ActivityRegistrationMapper registrationMapper;
    private final NotificationService notificationService;

    private boolean isManager(User user) {
        return user != null && ("ADMIN".equals(user.getRole()) || "LIBRARIAN".equals(user.getRole()));
    }

    @Override
    public List<Activity> listAll() {
        return activityMapper.selectAllWithInfo();
    }

    @Override
    public Activity getById(Long id) {
        Activity activity = activityMapper.selectById(id);
        if (activity == null) {
            throw new BusinessException(404, "活动不存在");
        }
        return activity;
    }

    @Override
    public void create(Activity activity, User currentUser) {
        validateActivity(activity);
        activity.setId(null);
        activity.setRegisteredCount(0);
        activity.setStatus("PUBLISHED");
        activity.setCreatorId(currentUser.getId());
        activity.setCreateTime(LocalDateTime.now());
        activity.setUpdateTime(LocalDateTime.now());
        activityMapper.insert(activity);
    }

    @Override
    public void update(Long id, Activity activity) {
        Activity exist = getById(id);
        validateActivity(activity);
        activity.setId(id);
        activity.setCreatorId(exist.getCreatorId());
        activity.setRegisteredCount(exist.getRegisteredCount());
        activity.setStatus(exist.getStatus());
        activity.setUpdateTime(LocalDateTime.now());
        activityMapper.updateById(activity);
    }

    @Override
    public void cancelActivity(Long id) {
        Activity activity = getById(id);
        activity.setStatus("CANCELLED");
        activity.setUpdateTime(LocalDateTime.now());
        activityMapper.updateById(activity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void register(Long activityId, User currentUser) {
        Activity activity = getById(activityId);
        if (!"PUBLISHED".equals(activity.getStatus())) {
            throw new BusinessException(400, "该活动已取消或结束，无法报名");
        }

        Long dup = registrationMapper.selectCount(new LambdaQueryWrapper<ActivityRegistration>()
                .eq(ActivityRegistration::getActivityId, activityId)
                .eq(ActivityRegistration::getUserId, currentUser.getId())
                .eq(ActivityRegistration::getActive, 1));
        if (dup != null && dup > 0) {
            throw new BusinessException(400, "您已报名该活动，请勿重复报名");
        }

        // 条件扣减名额：未满才 +1，影响行数 0 说明名额已满（并发防超卖）
        int affected = registrationMapper.occupySlot(activityId);
        if (affected == 0) {
            throw new BusinessException(400, "活动名额已满");
        }

        ActivityRegistration registration = new ActivityRegistration();
        registration.setActivityId(activityId);
        registration.setUserId(currentUser.getId());
        registration.setStatus("REGISTERED");
        registration.setActive(1);
        registration.setCreateTime(LocalDateTime.now());
        registration.setUpdateTime(LocalDateTime.now());
        registrationMapper.insert(registration);

        notificationService.notify(currentUser.getId(), "SYSTEM", "活动报名成功",
                "您已成功报名《" + activity.getTitle() + "》，请按时参加。",
                "activity:" + activityId + ":" + currentUser.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelRegistration(Long activityId, User currentUser) {
        ActivityRegistration registration = registrationMapper.selectOne(
                new LambdaQueryWrapper<ActivityRegistration>()
                        .eq(ActivityRegistration::getActivityId, activityId)
                        .eq(ActivityRegistration::getUserId, currentUser.getId())
                        .eq(ActivityRegistration::getActive, 1));
        if (registration == null) {
            throw new BusinessException(404, "未找到有效的报名记录");
        }
        if (!isManager(currentUser) && !registration.getUserId().equals(currentUser.getId())) {
            throw new BusinessException(403, "只能取消本人的报名");
        }
        registration.setStatus("CANCELLED");
        registration.setActive(null);
        registration.setUpdateTime(LocalDateTime.now());
        registrationMapper.updateById(registration);

        // 释放名额（条件回补，避免计数为负）
        registrationMapper.releaseSlot(activityId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void checkIn(Long registrationId, User currentUser) {
        if (!isManager(currentUser)) {
            throw new BusinessException(403, "仅馆员/管理员可登记签到");
        }
        ActivityRegistration registration = registrationMapper.selectById(registrationId);
        if (registration == null) {
            throw new BusinessException(404, "报名记录不存在");
        }
        if (!"REGISTERED".equals(registration.getStatus())) {
            throw new BusinessException(400, "当前状态不可签到");
        }
        registration.setStatus("CHECKED_IN");
        registration.setSignInTime(LocalDateTime.now());
        registration.setUpdateTime(LocalDateTime.now());
        registrationMapper.updateById(registration);
    }

    @Override
    public List<ActivityRegistration> listMine(User currentUser) {
        return registrationMapper.selectByUserId(currentUser.getId());
    }

    @Override
    public List<ActivityRegistration> listAllRegistrations() {
        return registrationMapper.selectAllWithInfo();
    }

    private void validateActivity(Activity activity) {
        if (!StringUtils.hasText(activity.getTitle())) {
            throw new BusinessException(400, "活动标题不能为空");
        }
        if (!StringUtils.hasText(activity.getType())) {
            throw new BusinessException(400, "活动类型不能为空");
        }
        if (activity.getCapacity() == null || activity.getCapacity() < 0) {
            throw new BusinessException(400, "名额上限必须为非负整数");
        }
        if (activity.getStartTime() == null || activity.getEndTime() == null) {
            throw new BusinessException(400, "活动起止时间不能为空");
        }
        if (activity.getEndTime().isBefore(activity.getStartTime())) {
            throw new BusinessException(400, "结束时间不能早于开始时间");
        }
    }
}
