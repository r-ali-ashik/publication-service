package com.embl.component;

import com.embl.config.AppProperties;
import com.embl.dto.grant.GrantsSearchResult;
import com.embl.exception.GrantsUnavailableException;
import com.embl.parser.GrantsSearchParser;
import tools.jackson.databind.JsonNode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@Slf4j
@Component
public class GrantClient {

    private final RestClient restClient;
    private final String baseUrl;
    private final GrantsSearchParser parser;

    public GrantClient(RestClient.Builder restClientBuilder,
                       AppProperties appProperties,
                       GrantsSearchParser parser) {
        this.baseUrl = trimTrailingSlash(appProperties.getEuropePmc().getGrantApi().getUrl());
        this.restClient = restClientBuilder.baseUrl(this.baseUrl).build();
        this.parser = parser;
    }

    public GrantsSearchResult search(String grantId) {
        log.debug("Fetching grant gid:{}", grantId);
        try {
            JsonNode body = restClient.get()
                    .uri(lookupUri(grantId))
                    .retrieve()
                    .body(JsonNode.class);

            return parser.parse(body);
        } catch (ResourceAccessException ex) {
            throw new GrantsUnavailableException(
                    HttpStatus.GATEWAY_TIMEOUT,
                    "Europe PMC Grants API timed out",
                    ex
            );
        } catch (RestClientResponseException ex) {
            throw new GrantsUnavailableException(
                    HttpStatus.BAD_GATEWAY,
                    "Europe PMC Grants API failed",
                    ex
            );
        } catch (RuntimeException ex) {
            throw new GrantsUnavailableException(
                    HttpStatus.BAD_GATEWAY,
                    "Europe PMC Grants API failed",
                    ex
            );
        }
    }

    private URI lookupUri(String grantId) {
        String encodedQuery = URLEncoder.encode("gid:" + grantId, StandardCharsets.UTF_8)
                .replace("+", "%20");
        return URI.create(baseUrl + "/query=" + encodedQuery + "&resultType=core&format=json");
    }

    private static String trimTrailingSlash(String url) {
        if (url != null && url.endsWith("/")) {
            return url.substring(0, url.length() - 1);
        }
        return url;
    }
}
