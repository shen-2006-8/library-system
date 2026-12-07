package com.imeic.library.controller;

import com.imeic.library.common.Result;
import com.imeic.library.common.annotation.OperationLog;
import com.imeic.library.entity.Activity;
import com.imeic.library.entity.ActivityRegistration;
import com.imeic.library.entity.User;
import com.imeic.library.service.ActivityService;
import com.imeic.library.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 读者活动接口：浏览/报名对登录用户开放；发布、编辑、取消、签到限馆员/管理员。
 */
@RestController
@RequestMapping("/activities")
@RequiredArgsConstructor
public class ActivityController {

    private final ActivityService activityService;
    private final AuthService authService;

    private User currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return authService.getCurrentUser(auth.getName());
    }

    @GetMapping
    public Result<List<Activity>> list() {
        return Result.ok(activityService.listAll());
    }

    @GetMapping("/{id}")
    public Result<Activity> get(@PathVariable Long id) {
        return Result.ok(activityService.getById(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('LIBRARIAN','ADMIN')")
    @OperationLog(action = "activity:manage", targetType = "Activity")
    public Result<Void> create(@RequestBody Activity activity) {
        activityService.create(activity, currentUser());
        return Result.ok();
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('LIBRARIAN','ADMIN')")
    @OperationLog(action = "activity:manage", targetType = "Activity")
    public Result<Void> update(@PathVariable Long id, @RequestBody Activity activity) {
        activityService.update(id, activity);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('LIBRARIAN','ADMIN')")
    @OperationLog(action = "activity:manage", targetType = "Activity")
    public Result<Void> cancel(@PathVariable Long id) {
        activityService.cancelActivity(id);
        return Result.ok();
    }

    @PostMapping("/{id}/register")
    @OperationLog(action = "activity:register", targetType = "ActivityRegistration")
    public Result<Void> register(@PathVariable Long id) {
        activityService.register(id, currentUser());
        return Result.ok();
    }

    @PostMapping("/{id}/cancel")
    @OperationLog(action = "activity:register", targetType = "ActivityRegistration")
    public Result<Void> cancelRegistration(@PathVariable Long id) {
        activityService.cancelRegistration(id, currentUser());
        return Result.ok();
    }

    @PostMapping("/registration/{registrationId}/checkin")
    @PreAuthorize("hasAnyRole('LIBRARIAN','ADMIN')")
    @OperationLog(action = "activity:checkin", targetType = "ActivityRegistration")
    public Result<Void> checkIn(@PathVariable Long registrationId) {
        activityService.checkIn(registrationId, currentUser());
        return Result.ok();
    }

    @GetMapping("/registrations/mine")
    public Result<List<ActivityRegistration>> mine() {
        return Result.ok(activityService.listMine(currentUser()));
    }

    @GetMapping("/registrations/all")
    @PreAuthorize("hasAnyRole('LIBRARIAN','ADMIN')")
    public Result<List<ActivityRegistration>> allRegistrations() {
        return Result.ok(activityService.listAllRegistrations());
    }
}
