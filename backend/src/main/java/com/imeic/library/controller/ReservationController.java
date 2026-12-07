package com.imeic.library.controller;

import com.imeic.library.common.Result;
import com.imeic.library.common.annotation.OperationLog;
import com.imeic.library.entity.Reservation;
import com.imeic.library.entity.User;
import com.imeic.library.service.AuthService;
import com.imeic.library.service.ReservationService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 预约接口：预约、取消、预约列表（读者看自己，管理员/馆员看全部）
 */
@RestController
@RequestMapping("/reservations")
@RequiredArgsConstructor
public class ReservationController {

    private final ReservationService reservationService;
    private final AuthService authService;

    private User currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return authService.getCurrentUser(auth.getName());
    }

    @GetMapping
    public Result<List<Reservation>> list() {
        return Result.ok(reservationService.listMine(currentUser()));
    }

    @PostMapping("/{bookId}")
    @OperationLog(action = "borrow:manage", targetType = "Reservation")
    public Result<Reservation> reserve(@PathVariable Integer bookId) {
        return Result.ok(reservationService.reserve(bookId, currentUser()));
    }

    @PostMapping("/cancel/{id}")
    @OperationLog(action = "borrow:manage", targetType = "Reservation")
    public Result<Void> cancel(@PathVariable Long id) {
        reservationService.cancel(id, currentUser());
        return Result.ok();
    }

    @PostMapping("/pickup/{id}")
    @OperationLog(action = "borrow:manage", targetType = "Reservation")
    public Result<Void> pickup(@PathVariable Long id) {
        reservationService.confirmPickup(id, currentUser());
        return Result.ok();
    }
}
