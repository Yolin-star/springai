package cn.edu.cdu.springaihomework.memory;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * 用于保存每个用户提取出的关键信息（订单号、商品名、地址等）
 */
@Data
@Document(collection = "user_contexts")
public class UserContextDocument {

    @Id
    private String id;

    /**
     * 用户 ID（与会话隔离使用的 userId 一致）
     */
    private String userId;

    /**
     * 原始 JSON 字符串，里面存订单号、商品名、地址等结构化信息
     */
    private String contextJson;
}

