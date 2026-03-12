package cn.edu.cdu.springaihomework.memory;

import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 题目一：自定义基于 MongoDB 的 ChatMemory 实现
 */
@Component
public class MongoDBChatMemory implements ChatMemory {

    private final MongoTemplate mongoTemplate;

    public MongoDBChatMemory(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    @Override
    public void add(String conversationId, Message message) {
        add(conversationId, List.of(message));
    }

    @Override
    public void add(String conversationId, List<Message> messages) {
        ChatSessionDocument session = findByConversationId(conversationId);
        if (session == null) {
            session = new ChatSessionDocument();
            session.setConversationId(conversationId);
            session.setMessages(new ArrayList<>());
        }

        List<ChatMessageDocument> newDocs = messages.stream()
                .map(this::toDocument)
                .collect(Collectors.toList());

        session.getMessages().addAll(newDocs);
        session.setUpdatedAt(Instant.now());

        mongoTemplate.save(session);
    }

    @Override
    public List<Message> get(String conversationId) {
        ChatSessionDocument session = findByConversationId(conversationId);
        if (session == null || session.getMessages() == null) {
            return List.of();
        }

        return session.getMessages().stream()
                .sorted(Comparator.comparing(ChatMessageDocument::getTimestamp))
                .map(this::toMessage)
                .collect(Collectors.toList());
    }

    @Override
    public void clear(String conversationId) {
        Query query = Query.query(Criteria.where("conversationId").is(conversationId));
        mongoTemplate.remove(query, ChatSessionDocument.class);
    }

    /**
     * 题目要求：按时间戳查询最近 N 条消息
     */
    public List<Message> getRecent(String conversationId, int limit) {
        ChatSessionDocument session = findByConversationId(conversationId);
        if (session == null || session.getMessages() == null || session.getMessages().isEmpty()) {
            return List.of();
        }

        return session.getMessages().stream()
                .sorted(Comparator.comparing(ChatMessageDocument::getTimestamp).reversed())
                .limit(limit)
                // 再按时间正序返回，方便拼到 Prompt 中
                .sorted(Comparator.comparing(ChatMessageDocument::getTimestamp))
                .map(this::toMessage)
                .collect(Collectors.toList());
    }

    // ---------------- 辅助方法 ----------------

    private ChatSessionDocument findByConversationId(String conversationId) {
        Query query = Query.query(Criteria.where("conversationId").is(conversationId));
        return mongoTemplate.findOne(query, ChatSessionDocument.class);
    }

    private ChatMessageDocument toDocument(Message message) {
        ChatMessageDocument doc = new ChatMessageDocument();
        doc.setTimestamp(Instant.now());
        doc.setContent(message.getText());
        doc.setRole(message.getMessageType().name());
        return doc;
    }

    private Message toMessage(ChatMessageDocument doc) {
        String role = doc.getRole();
        String content = doc.getContent();
        if ("USER".equalsIgnoreCase(role)) {
            return new UserMessage(content);
        }
        if ("ASSISTANT".equalsIgnoreCase(role)) {
            return new AssistantMessage(content);
        }
        if ("SYSTEM".equalsIgnoreCase(role)) {
            return new SystemMessage(content);
        }
        // 兜底当作用户消息
        return new UserMessage(content);
    }
}

