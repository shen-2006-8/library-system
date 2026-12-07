package com.imeic.library.service.impl;

import com.imeic.library.common.BusinessException;
import com.imeic.library.entity.Inquiry;
import com.imeic.library.entity.InquiryReply;
import com.imeic.library.entity.User;
import com.imeic.library.mapper.InquiryMapper;
import com.imeic.library.mapper.InquiryReplyMapper;
import com.imeic.library.service.InquiryService;
import com.imeic.library.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class InquiryServiceImpl implements InquiryService {

    private final InquiryMapper inquiryMapper;
    private final InquiryReplyMapper replyMapper;
    private final NotificationService notificationService;

    private boolean isManager(User user) {
        return user != null && ("ADMIN".equals(user.getRole()) || "LIBRARIAN".equals(user.getRole()));
    }

    @Override
    public Inquiry create(Inquiry inquiry, User currentUser) {
        if (!StringUtils.hasText(inquiry.getTitle())) {
            throw new BusinessException(400, "咨询标题不能为空");
        }
        if (!StringUtils.hasText(inquiry.getContent())) {
            throw new BusinessException(400, "咨询内容不能为空");
        }
        inquiry.setId(null);
        inquiry.setUserId(currentUser.getId());
        inquiry.setStatus("PENDING");
        inquiry.setKnowledge(0);
        inquiry.setCreateTime(LocalDateTime.now());
        inquiry.setUpdateTime(LocalDateTime.now());
        inquiryMapper.insert(inquiry);
        return inquiry;
    }

    @Override
    public List<Inquiry> listMine(User currentUser) {
        return inquiryMapper.selectByUserId(currentUser.getId());
    }

    @Override
    public List<Inquiry> listAll() {
        return inquiryMapper.selectAllWithInfo();
    }

    @Override
    public List<Inquiry> knowledge() {
        return inquiryMapper.selectKnowledge();
    }

    @Override
    public Inquiry detail(Long id, User currentUser) {
        Inquiry inquiry = getOwned(id, currentUser);
        return inquiry;
    }

    @Override
    public List<InquiryReply> replies(Long inquiryId, User currentUser) {
        getOwned(inquiryId, currentUser);
        return replyMapper.selectByInquiryId(inquiryId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void assign(Long id, User currentUser) {
        if (!isManager(currentUser)) {
            throw new BusinessException(403, "仅馆员/管理员可接单");
        }
        Inquiry inquiry = requireInquiry(id);
        if (!"PENDING".equals(inquiry.getStatus())) {
            throw new BusinessException(400, "当前状态不可接单");
        }
        inquiry.setStatus("ASSIGNED");
        inquiry.setHandlerId(currentUser.getId());
        inquiry.setUpdateTime(LocalDateTime.now());
        inquiryMapper.updateById(inquiry);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reply(Long id, String content, Integer knowledge, User currentUser) {
        if (!isManager(currentUser)) {
            throw new BusinessException(403, "仅馆员/管理员可答复");
        }
        if (!StringUtils.hasText(content)) {
            throw new BusinessException(400, "答复内容不能为空");
        }
        Inquiry inquiry = requireInquiry(id);
        if ("CLOSED".equals(inquiry.getStatus())) {
            throw new BusinessException(400, "工单已关闭，无法答复");
        }
        if (inquiry.getHandlerId() == null) {
            inquiry.setHandlerId(currentUser.getId());
        }
        inquiry.setStatus("REPLIED");
        inquiry.setReplyContent(content);
        inquiry.setReplyTime(LocalDateTime.now());
        inquiry.setKnowledge(knowledge != null && knowledge == 1 ? 1 : 0);
        inquiry.setUpdateTime(LocalDateTime.now());
        inquiryMapper.updateById(inquiry);

        InquiryReply reply = new InquiryReply();
        reply.setInquiryId(id);
        reply.setSenderRole("LIBRARIAN");
        reply.setSenderId(currentUser.getId());
        reply.setContent(content);
        reply.setCreateTime(LocalDateTime.now());
        replyMapper.insert(reply);

        notificationService.notify(inquiry.getUserId(), "SYSTEM", "咨询已答复",
                "您咨询的《" + inquiry.getTitle() + "》已有新答复，请查看。",
                "inquiry-reply:" + id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void followUp(Long id, String content, User currentUser) {
        if (!StringUtils.hasText(content)) {
            throw new BusinessException(400, "追问内容不能为空");
        }
        Inquiry inquiry = getOwned(id, currentUser);
        if ("CLOSED".equals(inquiry.getStatus())) {
            throw new BusinessException(400, "工单已关闭，无法追问");
        }
        inquiry.setStatus("ASSIGNED");
        inquiry.setUpdateTime(LocalDateTime.now());
        inquiryMapper.updateById(inquiry);

        InquiryReply reply = new InquiryReply();
        reply.setInquiryId(id);
        reply.setSenderRole("READER");
        reply.setSenderId(currentUser.getId());
        reply.setContent(content);
        reply.setCreateTime(LocalDateTime.now());
        replyMapper.insert(reply);
    }

    @Override
    public void close(Long id, User currentUser) {
        Inquiry inquiry = getOwned(id, currentUser);
        inquiry.setStatus("CLOSED");
        inquiry.setUpdateTime(LocalDateTime.now());
        inquiryMapper.updateById(inquiry);
    }

    private Inquiry requireInquiry(Long id) {
        Inquiry inquiry = inquiryMapper.selectById(id);
        if (inquiry == null) {
            throw new BusinessException(404, "工单不存在");
        }
        return inquiry;
    }

    private Inquiry getOwned(Long id, User currentUser) {
        Inquiry inquiry = requireInquiry(id);
        if (!isManager(currentUser) && !inquiry.getUserId().equals(currentUser.getId())) {
            throw new BusinessException(403, "无权查看该工单");
        }
        return inquiry;
    }
}
