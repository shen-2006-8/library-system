package com.imeic.library.service;

import com.imeic.library.entity.Inquiry;
import com.imeic.library.entity.InquiryReply;
import com.imeic.library.entity.User;

import java.util.List;

/**
 * 参考咨询服务：提问、接单、答复、追问、关闭与知识库沉淀；按角色控制访问范围。
 */
public interface InquiryService {

    /** 读者提问 */
    Inquiry create(Inquiry inquiry, User currentUser);

    /** 我的工单 */
    List<Inquiry> listMine(User currentUser);

    /** 全部工单（馆员/管理员） */
    List<Inquiry> listAll();

    /** 知识库沉淀列表 */
    List<Inquiry> knowledge();

    /** 工单详情（读者仅可查看本人） */
    Inquiry detail(Long id, User currentUser);

    /** 工单回复记录 */
    List<InquiryReply> replies(Long inquiryId, User currentUser);

    /** 接单（馆员/管理员） */
    void assign(Long id, User currentUser);

    /** 馆员答复（可勾选沉淀知识库） */
    void reply(Long id, String content, Integer knowledge, User currentUser);

    /** 读者追问 */
    void followUp(Long id, String content, User currentUser);

    /** 关闭工单（本人或馆员/管理员） */
    void close(Long id, User currentUser);
}
