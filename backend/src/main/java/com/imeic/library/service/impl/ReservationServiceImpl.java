package com.imeic.library.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.imeic.library.common.BusinessException;
import com.imeic.library.entity.Book;
import com.imeic.library.entity.Reservation;
import com.imeic.library.entity.User;
import com.imeic.library.mapper.BookMapper;
import com.imeic.library.mapper.ReservationMapper;
import com.imeic.library.service.ConfigKeys;
import com.imeic.library.service.NotificationService;
import com.imeic.library.service.ReservationService;
import com.imeic.library.service.SystemConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ReservationServiceImpl implements ReservationService {

    private final ReservationMapper reservationMapper;
    private final BookMapper bookMapper;
    private final SystemConfigService systemConfigService;
    private final NotificationService notificationService;

    private boolean isManager(User user) {
        return user != null && ("ADMIN".equals(user.getRole()) || "LIBRARIAN".equals(user.getRole()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Reservation reserve(Integer bookId, User currentUser) {
        Book book = bookMapper.selectById(bookId);
        if (book == null) {
            throw new BusinessException(404, "图书不存在");
        }
        if (book.getStock() != null && book.getStock() > 0) {
            throw new BusinessException(400, "图书在馆，可直接借阅，无需预约");
        }

        Long dup = reservationMapper.selectCount(new LambdaQueryWrapper<Reservation>()
                .eq(Reservation::getUserId, currentUser.getId())
                .eq(Reservation::getBookId, bookId)
                .eq(Reservation::getActive, 1));
        if (dup != null && dup > 0) {
            throw new BusinessException(400, "您已预约该书，请勿重复预约");
        }

        int limit = systemConfigService.getInt(ConfigKeys.RESERVATION_LIMIT, 3);
        Long activeCount = reservationMapper.selectCount(new LambdaQueryWrapper<Reservation>()
                .eq(Reservation::getUserId, currentUser.getId())
                .eq(Reservation::getActive, 1));
        if (activeCount != null && activeCount >= limit) {
            throw new BusinessException(400, "预约数量已达上限（" + limit + " 册）");
        }

        Integer maxNo = reservationMapper.selectObjs(new LambdaQueryWrapper<Reservation>()
                .select(Reservation::getQueueNo)
                .eq(Reservation::getBookId, bookId)
                .in(Reservation::getStatus, "PENDING", "NOTIFIED"))
                .stream().map(o -> ((Number) o).intValue()).max(Integer::compare).orElse(0);

        Reservation reservation = new Reservation();
        reservation.setUserId(currentUser.getId());
        reservation.setBookId(bookId);
        reservation.setStatus("PENDING");
        reservation.setQueueNo(maxNo == null ? 1 : maxNo + 1);
        reservation.setActive(1);
        reservation.setCreateTime(LocalDateTime.now());
        reservation.setUpdateTime(LocalDateTime.now());
        reservationMapper.insert(reservation);
        return reservation;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancel(Long reservationId, User currentUser) {
        Reservation reservation = reservationMapper.selectById(reservationId);
        if (reservation == null) {
            throw new BusinessException(404, "预约记录不存在");
        }
        if (!isManager(currentUser) && !reservation.getUserId().equals(currentUser.getId())) {
            throw new BusinessException(403, "只能取消自己的预约");
        }
        if (!"PENDING".equals(reservation.getStatus()) && !"NOTIFIED".equals(reservation.getStatus())) {
            throw new BusinessException(400, "当前状态不可取消");
        }
        reservation.setStatus("CANCELLED");
        reservation.setActive(null);
        reservation.setUpdateTime(LocalDateTime.now());
        reservationMapper.updateById(reservation);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void confirmPickup(Long reservationId, User currentUser) {
        Reservation reservation = reservationMapper.selectById(reservationId);
        if (reservation == null) {
            throw new BusinessException(404, "预约记录不存在");
        }
        if (!isManager(currentUser) && !reservation.getUserId().equals(currentUser.getId())) {
            throw new BusinessException(403, "只能确认本人的预约");
        }
        if (!"NOTIFIED".equals(reservation.getStatus())) {
            throw new BusinessException(400, "当前状态不可确认取走");
        }
        reservation.setStatus("DONE");
        reservation.setActive(null);
        reservation.setUpdateTime(LocalDateTime.now());
        reservationMapper.updateById(reservation);
    }

    @Override
    public List<Reservation> listMine(User currentUser) {
        if (isManager(currentUser)) {
            return reservationMapper.selectAllWithInfo();
        }
        return reservationMapper.selectByUserId(currentUser.getId());
    }

    @Override
    public List<Reservation> listAll() {
        return reservationMapper.selectAllWithInfo();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void notifyNextInQueue(Integer bookId) {
        Book book = bookMapper.selectById(bookId);
        if (book == null || book.getStock() == null || book.getStock() <= 0) {
            return;
        }
        Reservation first = reservationMapper.selectOne(new LambdaQueryWrapper<Reservation>()
                .eq(Reservation::getBookId, bookId)
                .eq(Reservation::getStatus, "PENDING")
                .orderByAsc(Reservation::getQueueNo)
                .last("LIMIT 1"));
        if (first == null) {
            return;
        }
        int holdDays = systemConfigService.getInt(ConfigKeys.RESERVATION_HOLD_DAYS, 3);
        LocalDate deadline = LocalDate.now().plusDays(holdDays);
        first.setStatus("NOTIFIED");
        first.setNotifyTime(LocalDateTime.now());
        first.setHoldDeadline(deadline);
        first.setUpdateTime(LocalDateTime.now());
        reservationMapper.updateById(first);

        notificationService.notify(first.getUserId(), "RESERVATION_NOTICE", "到书通知",
                "《" + book.getBookname() + "》已到馆，请在 " + deadline + " 前到馆取走，逾期预约将自动释放。",
                "resv:" + first.getId() + ":notify");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int releaseExpired() {
        List<Reservation> expired = reservationMapper.selectList(new LambdaQueryWrapper<Reservation>()
                .eq(Reservation::getStatus, "NOTIFIED")
                .lt(Reservation::getHoldDeadline, LocalDate.now()));
        if (expired.isEmpty()) {
            return 0;
        }
        Set<Integer> bookIds = expired.stream().map(Reservation::getBookId).collect(Collectors.toSet());
        for (Reservation r : expired) {
            r.setStatus("EXPIRED");
            r.setActive(null);
            r.setUpdateTime(LocalDateTime.now());
            reservationMapper.updateById(r);
        }
        // 释放后若仍有库存，顺次通知下一队
        for (Integer bookId : bookIds) {
            notifyNextInQueue(bookId);
        }
        return expired.size();
    }
}
