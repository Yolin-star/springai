package cn.edu.cdu.springaihomework.controller;

import cn.edu.cdu.springaihomework.memory.MongoDBChatMemory;
import cn.edu.cdu.springaihomework.memory.UserContextDocument;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;

/**
 * 题目二：多轮对话上下文感知的客服机器人
 */
@RestController
@RequestMapping("/cs")
@Tag(name = "客服机器人接口")
public class CustomerServiceController {

    @Autowired
    private ChatModel chatModel;

    @Autowired
    private MongoDBChatMemory chatMemory;

    @Autowired
    private MongoTemplate mongoTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    /**
     * 与客服机器人多轮对话
     *
     * 会话隔离：使用 userId 作为 conversationId
     */
    @PostMapping("/chat/{userId}")
    @Operation(summary = "多轮对话客服机器人（带上下文记忆）")
    public String chat(@PathVariable String userId, @RequestBody String userInput) {
        String conversationId = userId;

        // 1. 取出该用户最近 N 条消息，作为上下文
        int recentSize = 20;
        List<Message> history = chatMemory.getRecent(conversationId, recentSize);

        // 2. 系统提示：说明这是电商客服，要求记住订单号、商品名、地址等
        String systemPrompt = """
                你是一个电商平台的智能客服机器人。
                需要在多轮对话中记住用户的关键信息，例如订单号、商品名称、收货地址等，
                并在后续对话中适当地进行引用。
                如果你已经知道用户之前提到的订单或地址，可以主动帮他确认。
                """;

        List<Message> messages = new ArrayList<>();
        messages.add(new SystemMessage(systemPrompt));
        messages.addAll(history);
        UserMessage currentUserMessage = new UserMessage(userInput);
        messages.add(currentUserMessage);

        // 3. 调用大模型生成回复
        Prompt prompt = new Prompt(messages);
        AssistantMessage assistantMessage =
                (AssistantMessage) chatModel.call(prompt).getResult().getOutput();

        // 4. 把本轮的 user / assistant 消息写入 MongoDB 记忆，实现持久化
        chatMemory.add(conversationId, List.of(currentUserMessage, assistantMessage));

        // 5. 额外调用一次模型，提取结构化上下文，并保存到 MongoDB
        extractAndSaveContext(userId);

        // 6. 返回客服回复内容
        return assistantMessage.getText();
    }

    /**
     * 记忆回顾接口：用户再次登录时，可以查看之前对话的简要历史
     */
    @GetMapping("/history/{userId}")
    @Operation(summary = "查看指定用户的历史对话（用于验证记忆持久化）")
    public List<String> history(@PathVariable String userId) {
        List<Message> history = chatMemory.get(userId);
        List<String> result = new ArrayList<>();
        for (Message message : history) {
            result.add(message.getMessageType().name() + ": " + message.getText());
        }
        return result;
    }

    /**
     * 查看为该用户提取并保存的结构化上下文信息
     */
    @GetMapping("/context/{userId}")
    @Operation(summary = "查看为指定用户提取的结构化上下文（订单号、商品名、地址等）")
    public String context(@PathVariable String userId) {
        Query query = Query.query(Criteria.where("userId").is(userId));
        UserContextDocument doc = mongoTemplate.findOne(query, UserContextDocument.class);
        if (doc == null) {
            return "{}";
        }
        return doc.getContextJson();
    }

    /**
     * 使用大模型从该用户的完整对话中提取关键信息并保存。
     * 这里只是作业示例，实际项目中可以做缓存和截断。
     */
    private void extractAndSaveContext(String userId) {
        List<Message> allMessages = chatMemory.get(userId);
        if (allMessages.isEmpty()) {
            return;
        }

        StringBuilder conversationText = new StringBuilder();
        for (Message m : allMessages) {
            conversationText.append(m.getMessageType().name())
                    .append(": ")
                    .append(m.getText())
                    .append("\n");
        }

        String systemPrompt = """
                你是一个信息抽取助手。
                请从下面这段客服对话中抽取与电商相关的关键信息，并以 JSON 格式返回。
                字段包括（没有就填 null 或空字符串）：
                - orderId: 用户提到的订单号
                - productName: 用户咨询的商品名称
                - address: 用户的收货地址
                只返回 JSON 字符串，不要任何额外说明。
                """;

        List<Message> messages = List.of(
                new SystemMessage(systemPrompt),
                new UserMessage(conversationText.toString())
        );
        Prompt prompt = new Prompt(messages);
        String json = chatModel.call(prompt).getResult().getOutput().getText();

        // 简单校验 JSON 格式，避免存入错误内容
        try {
            JsonNode ignored = objectMapper.readTree(json);
        } catch (Exception e) {
            // 如果解析失败就不保存，避免脏数据
            return;
        }

        Query query = Query.query(Criteria.where("userId").is(userId));
        UserContextDocument existing = mongoTemplate.findOne(query, UserContextDocument.class);
        if (existing == null) {
            existing = new UserContextDocument();
            existing.setUserId(userId);
        }
        existing.setContextJson(json);
        mongoTemplate.save(existing);
    }
}

