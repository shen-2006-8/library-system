package com.imeic.library.controller;

import com.imeic.library.common.Result;
import com.imeic.library.common.annotation.OperationLog;
import com.imeic.library.dto.InquiryReplyRequest;
import com.imeic.library.entity.Inquiry;
import com.imeic.library.entity.InquiryReply;
import com.imeic.library.entity.User;
import com.imeic.library.service.AuthService;
import com.imeic.library.service.InquiryService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 参考咨询接口：读者提问/追问/关闭本人工单；馆员/管理员接单、答复、查看全部。
 */
@RestController
@RequestMapping("/inquiries")
@RequiredArgsConstructor
public class InquiryController {

    private final InquiryService inquiryService;
    private final AuthService authService;

    private User currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return authService.getCurrentUser(auth.getName());
    }

    @PostMapping
    @OperationLog(action = "inquiry:create", targetType = "Inquiry")
    public Result<Inquiry> create(@RequestBody Inquiry inquiry) {
        return Result.ok(inquiryService.create(inquiry, currentUser()));
    }

    @GetMapping("/mine")
    public Result<List<Inquiry>> mine() {
        return Result.ok(inquiryService.listMine(currentUser()));
    }

    @GetMapping("/all")
    @PreAuthorize("hasAnyRole('LIBRARIAN','ADMIN')")
    public Result<List<Inquiry>> all() {
        return Result.ok(inquiryService.listAll());
    }

    @GetMapping("/knowledge")
    public Result<List<Inquiry>> knowledge() {
        return Result.ok(inquiryService.knowledge());
    }

    @GetMapping("/{id}")
    public Result<Inquiry> detail(@PathVariable Long id) {
        return Result.ok(inquiryService.detail(id, currentUser()));
    }

    @GetMapping("/{id}/replies")
    public Result<List<InquiryReply>> replies(@PathVariable Long id) {
        return Result.ok(inquiryService.replies(id, currentUser()));
    }

    @PostMapping("/{id}/assign")
    @PreAuthorize("hasAnyRole('LIBRARIAN','ADMIN')")
    @OperationLog(action = "inquiry:handle", targetType = "Inquiry")
    public Result<Void> assign(@PathVariable Long id) {
        inquiryService.assign(id, currentUser());
        return Result.ok();
    }

    @PostMapping("/{id}/reply")
    @PreAuthorize("hasAnyRole('LIBRARIAN','ADMIN')")
    @OperationLog(action = "inquiry:handle", targetType = "Inquiry")
    public Result<Void> reply(@PathVariable Long id, @RequestBody InquiryReplyRequest request) {
        inquiryService.reply(id, request.getContent(), request.getKnowledge(), currentUser());
        return Result.ok();
    }

    @PostMapping("/{id}/followup")
    @OperationLog(action = "inquiry:create", targetType = "Inquiry")
    public Result<Void> followUp(@PathVariable Long id, @RequestBody InquiryReplyRequest request) {
        inquiryService.followUp(id, request.getContent(), currentUser());
        return Result.ok();
    }

    @PostMapping("/{id}/close")
    @OperationLog(action = "inquiry:handle", targetType = "Inquiry")
    public Result<Void> close(@PathVariable Long id) {
        inquiryService.close(id, currentUser());
        return Result.ok();
    }
}
