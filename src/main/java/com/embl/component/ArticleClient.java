package com.embl.component;

import com.embl.config.AppProperties;
import com.embl.dto.article.ArticlesSearchResult;
import com.embl.exception.ArticlesUnavailableException;
import com.embl.parser.ArticlesSearchParser;
import tools.jackson.databind.JsonNode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

@Slf4j
@Component
public class ArticleClient {

    private final RestClient restClient;
    private final ArticlesSearchParser articlesSearchParser;

    public ArticleClient(RestClient.Builder restClientBuilder,
                         AppProperties appProperties,
                         ArticlesSearchParser parser) {
        this.restClient = restClientBuilder
                .baseUrl(appProperties.getEuropePmc().getArticleApi().getUrl())
                .build();
        this.articlesSearchParser = parser;
    }

    public ArticlesSearchResult search(String query, int pageSize, String cursorMark) {
        String mark = (cursorMark == null || cursorMark.isBlank()) ? "*" : cursorMark;
        log.debug("Searching articles query='{}' pageSize={} cursorMark={}", query, pageSize, mark);
        try {
            JsonNode body = restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .queryParam("query", query)
                            .queryParam("resultType", "core")
                            .queryParam("format", "json")
                            .queryParam("pageSize", pageSize)
                            .queryParam("cursorMark", mark)
                            .build())
                    .retrieve()
                    .body(JsonNode.class);

            return articlesSearchParser.parse(body);
        } catch (ResourceAccessException ex) {
            throw new ArticlesUnavailableException(
                    HttpStatus.GATEWAY_TIMEOUT,
                    "Europe PMC Articles API timed out",
                    ex
            );
        } catch (RestClientResponseException ex) {
            throw new ArticlesUnavailableException(
                    HttpStatus.BAD_GATEWAY,
                    "Europe PMC Articles API failed",
                    ex
            );
        } catch (RuntimeException ex) {
            throw new ArticlesUnavailableException(
                    HttpStatus.BAD_GATEWAY,
                    "Europe PMC Articles API failed",
                    ex
            );
        }
    }
}
