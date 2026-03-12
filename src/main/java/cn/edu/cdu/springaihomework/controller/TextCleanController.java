package cn.edu.cdu.springaihomework.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.chat.prompt.SystemPromptTemplate;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/ai")
@Tag(name = "作业接口")
public class TextCleanController {

    @Autowired
    private ChatModel chatModel;

    /**
     * 0311 作业一：混乱文本整理 API
     * 适用场景：PDF 复制内容、会议录音转文字等大段混乱文本 → 整理成清晰格式
     */
    @PostMapping("/clean")
    @Operation(summary = "0311作业一：混乱文本整理（PDF/会议记录等）")
    public String cleanText(@RequestBody String rawText) {
        String systemPrompt = """
                你是一个专业的文本整理助手。
                用户会提供大段混乱的文本（例如从 PDF 复制的、或会议录音转写的），请整理成清晰易读的格式。
                要求：
                1. 使用 Markdown：添加合适的一级/二级标题和分段
                2. 修正明显的错别字和语法错误
                3. 去除重复、无意义的换行和空格
                4. 保持原文意思不变
                5. 最后一行以"【摘要】："开头写一句话总结
                只输出整理后的正文，不要额外解释。
                """;

        Prompt prompt = new Prompt(List.of(
                new SystemMessage(systemPrompt),
                new UserMessage("请整理以下文本：\n\n" + rawText)
        ));

        return chatModel.call(prompt).getResult().getOutput().getText();
    }

    /**
     * 0311 作业二：JSON 生成器 - 从非结构化文本中提取结构化数据
     * 适用场景：招聘 JD 中提取职位要求、商品描述中提取规格参数等
     */
    @PostMapping("/extract")
    @Operation(summary = "0311作业二：从文本提取结构化 JSON（职位/商品等）")
    public String extractJson(@RequestBody String text) {
        String systemPrompt = """
                你是一个信息提取专家，擅长从非结构化文本中抽取结构化数据。
                典型场景包括：从招聘 JD 中提取职位名称、任职要求、薪资范围等；从商品描述中提取规格参数、品牌、型号等。
                请根据用户提供的文本内容，自动判断类型并提取关键字段，以 JSON 格式返回。
                要求：只返回合法的 JSON，不要有任何多余文字、说明或代码块标记（如 ```json）。
                """;

        Prompt prompt = new Prompt(List.of(
                new SystemMessage(systemPrompt),
                new UserMessage("请从以下文本中提取结构化信息：\n\n" + text)
        ));

        return chatModel.call(prompt).getResult().getOutput().getText();
    }
}