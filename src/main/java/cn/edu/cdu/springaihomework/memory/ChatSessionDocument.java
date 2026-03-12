package cn.edu.cdu.springaihomework.memory;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Data
@Document(collection = "chat_sessions")
public class ChatSessionDocument {

    @Id
    private String id;

    /**
     * 会话 ID（题目要求：每个会话一个文档）
     * 题目二中我们会直接使用 userId 作为 conversationId
     */
    private String conversationId;

    /**
     * 当前会话内的所有消息
     */
    private List<ChatMessageDocument> messages = new ArrayList<>();

    /**
     * 最后更新时间
     */
    private Instant updatedAt;
}

