package com.imeic.library.service;

import com.imeic.library.entity.Reservation;
import com.imeic.library.entity.User;

import java.util.List;

/**
 * 图书预约服务：基于书目预约（不引入馆藏副本表），排队、取消、到书通知、过期释放。
 */
public interface ReservationService {

    /** 预约图书（库存为 0 时可约，防重复、受预约上限约束） */
    Reservation reserve(Integer bookId, User currentUser);

    /** 取消预约（本人或管理员） */
    void cancel(Long reservationId, User currentUser);

    /** 取走确认：NOTIFIED → DONE（本人或管理员），结束有效预约 */
    void confirmPickup(Long reservationId, User currentUser);

    /** 我的预约 */
    List<Reservation> listMine(User currentUser);

    /** 全部预约（管理员/馆员） */
    List<Reservation> listAll();

    /** 还书后触发：为该书排队队首发到书通知 */
    void notifyNextInQueue(Integer bookId);

    /** 过期释放超时未取的预约，返回释放条数 */
    int releaseExpired();
}
