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
@Schema(description = "每日推荐")
public class DailyRecommendDTO {

    @Schema(description = "日期")
    private String date;

    @Schema(description = "每日成语")
    private IdiomDTO idiom;

    @Schema(description = "时事热点列表")
    private List<HotTopicDTO> hotTopics;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "成语推荐")
    public static class IdiomDTO {
        @Schema(description = "成语")
        private String word;

        @Schema(description = "拼音")
        private String pinyin;

        @Schema(description = "出处")
        private String source;

        @Schema(description = "释义")
        private String meaning;

        @Schema(description = "例句")
        private String example;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "时事热点")
    public static class HotTopicDTO {
        @Schema(description = "热点ID")
        private String id;

        @Schema(description = "标题")
        private String title;

        @Schema(description = "摘要")
        private String summary;

        @Schema(description = "分类标签")
        private String category;

        @Schema(description = "外部链接（可选）")
        private String url;

        @Schema(description = "热度值")
        private String hot;
    }
}
