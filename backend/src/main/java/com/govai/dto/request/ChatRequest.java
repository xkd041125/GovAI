package com.govai.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.List;

@Data
@Schema(description = "AI聊天请求")
public class ChatRequest {

    @NotBlank(message = "问题不能为空")
    @Schema(description = "用户问题", required = true)
    private String question;

    @Schema(description = "历史消息列表")
    private List<ChatMessage> history;

    @Data
    @Schema(description = "聊天消息")
    public static class ChatMessage {

        @Schema(description = "角色：user/assistant", example = "user")
        private String role;

        @Schema(description = "消息内容")
        private String content;
    }
}
