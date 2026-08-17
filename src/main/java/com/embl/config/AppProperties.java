package com.embl.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private final EuropePmc europePmc;
    private final Search search;

    @Data
    public static class EuropePmc {
        private final ArticleApi articleApi;
        private final GrantApi grantApi;
        @Data
        public static class ArticleApi {
            private String url;
        }

        @Data
        public static class GrantApi {
            private String url;
            private Long timeoutMs;
            private Executor executor;

            @Data
            public static class Executor {
                private Integer poolSize;
                private Integer queueCapacity;
                private Integer awaitTerminationSeconds;
            }
        }
    }

    @Data
    public static class Search {
        private Integer defaultLimit;
        private Integer maxLimit;
        private Long httpTimeoutMs;
    }
}
