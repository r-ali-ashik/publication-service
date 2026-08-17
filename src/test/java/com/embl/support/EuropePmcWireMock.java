package com.embl.support;

import com.github.tomakehurst.wiremock.junit5.WireMockExtension;

import java.io.IOException;
import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

import static com.github.tomakehurst.wiremock.client.WireMock.*;

public final class EuropePmcWireMock {

    private static final String EMPTY_GRANT = """
            {"HitCount":"0","RecordList":{}}
            """;

    private final WireMockExtension wireMock;

    public EuropePmcWireMock(WireMockExtension wireMock) {
        this.wireMock = wireMock;
    }

    public String articleUrl() {
        return wireMock.baseUrl() + "/search";
    }

    public String grantUrl() {
        return wireMock.baseUrl() + "/get";
    }

    public void stubEmptyGrantLookup() {
        wireMock.stubFor(get(urlMatching("/get/query=.*"))
                .atPriority(10)
                .willReturn(okJson(EMPTY_GRANT)));
    }

    public void stubArticle(String classpath) {
        wireMock.stubFor(get(urlPathEqualTo("/search"))
                .atPriority(1)
                .willReturn(okJson(readClasspath(classpath))));
    }

    public void stubArticleError(int status) {
        wireMock.stubFor(get(urlPathEqualTo("/search"))
                .atPriority(1)
                .willReturn(aResponse()
                        .withStatus(status)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"error\":\"stubbed failure\"}")));
    }

    public void stubGrant(String grantId, String classpath) {
        wireMock.stubFor(get(urlEqualTo(grantLookupPath(grantId)))
                .atPriority(1)
                .willReturn(okJson(readClasspath(classpath))));
    }

    public void stubGrantError(int status) {
        wireMock.resetMappings();
        wireMock.stubFor(get(urlMatching("/get.*"))
                .willReturn(aResponse()
                        .withStatus(status)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"error\":\"stubbed failure\"}")));
    }

    private static String grantLookupPath(String grantId) {
        String encodedQuery = URLEncoder.encode("gid:" + grantId, StandardCharsets.UTF_8)
                .replace("+", "%20");
        return "/get/query=" + encodedQuery + "&resultType=core&format=json";
    }

    static String readClasspath(String classpath) {
        try (InputStream in = EuropePmcWireMock.class.getClassLoader().getResourceAsStream(classpath)) {
            if (in == null) {
                throw new IllegalArgumentException("Missing classpath resource: " + classpath);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new IllegalStateException("Could not read " + classpath, ex);
        }
    }
}
