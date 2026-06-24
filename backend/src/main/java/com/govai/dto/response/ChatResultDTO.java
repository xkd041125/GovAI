package com.govai.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "RAG问答结果")
public class ChatResultDTO {

    @Schema(description = "AI回答内容")
    private String answer;

    @Schema(description = "引用来源列表")
    private List<SourceDTO> sources;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "来源信息")
    public static class SourceDTO {

        @Schema(description = "文档标题")
        private String title;

        @Schema(description = "来源出处")
        private String source;

        @Schema(description = "发布时间")
        private String publishTime;

        @Schema(description = "摘要片段")
        private String excerpt;
    }
}
