package cn.edu.cdu.springaihomework.memory;

import lombok.Data;

import java.time.Instant;

@Data
public class ChatMessageDocument {

    /**
     * 角色：USER / ASSISTANT / SYSTEM 等
     */
    private String role;

    /**
     * 文本内容
     */
    private String content;

    /**
     * 消息时间戳
     */
    private Instant timestamp;
}

