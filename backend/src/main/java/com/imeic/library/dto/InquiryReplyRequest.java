package com.imeic.library.dto;

import lombok.Data;

/**
 * 咨询答复/追问请求体
 */
@Data
public class InquiryReplyRequest {

    /** 答复或追问内容 */
    private String content;

    /** 答复是否沉淀知识库：1 是 / 0 否（仅答复使用） */
    private Integer knowledge;
}
