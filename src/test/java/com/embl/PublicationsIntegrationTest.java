package com.embl;

import com.embl.support.EuropePmcWireMock;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class PublicationsIntegrationTest {

    @RegisterExtension
    static final WireMockExtension wireMockExtension = WireMockExtension.newInstance()
            .options(wireMockConfig().dynamicPort())
            .build();

    private static final EuropePmcWireMock EUROPE_PMC_WIRE_MOCK = new EuropePmcWireMock(wireMockExtension);

    @Autowired
    private MockMvc mockMvc;

    @DynamicPropertySource
    static void europePmcUrls(DynamicPropertyRegistry registry) {
        registry.add("app.europe-pmc.article-api.url", EUROPE_PMC_WIRE_MOCK::articleUrl);
        registry.add("app.europe-pmc.grant-api.url", EUROPE_PMC_WIRE_MOCK::grantUrl);
        registry.add("app.europe-pmc.grant-api.timeout-ms", () -> "2000");
    }

    @BeforeEach
    void stubEuropePmc() {
        EUROPE_PMC_WIRE_MOCK.stubEmptyGrantLookup();
    }

    @Test
    void classifiesResolvedUnresolvedAndFunderMismatch() throws Exception {
        EUROPE_PMC_WIRE_MOCK.stubArticle("fixtures/articles/MED-42062290.json");
        EUROPE_PMC_WIRE_MOCK.stubGrant("224486/Z/21/Z", "fixtures/grants/224486-Z-21-Z.json");
        EUROPE_PMC_WIRE_MOCK.stubGrant("10748", "fixtures/grants/10748.json");

        String body = searchPublications("EXT_ID:42062290 SRC:MED", 1);

        Map<String, Object> wellcome = grant(body, "224486/Z/21/Z");
        assertEquals("resolved", wellcome.get("status"));
        assertNull(wellcome.get("reason"));

        Map<String, Object> bbsrc = grant(body, "BB/R006075/1", "RCUK | Biotechnology and Biological Sciences Research Council");
        assertEquals("unresolved", bbsrc.get("status"));
        assertEquals("no_grist_record", bbsrc.get("reason"));

        Map<String, Object> lifeArc = grant(body, "10748");
        assertEquals("ambiguous", lifeArc.get("status"));
        assertEquals("funder_mismatch", lifeArc.get("reason"));

        Map<String, Object> nihr = grantByAgency(body, "NIHR Cambridge Biomedical Research Centre");
        assertEquals("unresolved", nihr.get("status"));
        assertEquals("missing_grant_id", nihr.get("reason"));
    }

    @Test
    void resolvesGrantWhenReportedIdMatchesGristAlias() throws Exception {
        EUROPE_PMC_WIRE_MOCK.stubArticle("fixtures/articles/MED-28200016-alias.json");
        EUROPE_PMC_WIRE_MOCK.stubGrant("A10748", "fixtures/grants/A10748.json");

        String body = searchPublications("EXT_ID:28200016 SRC:MED", 1);

        Map<String, Object> alias = grant(body, "A10748");
        assertEquals("resolved", alias.get("status"));
        assertNull(alias.get("reason"));
    }

    @Test
    void resolvesGrantUsingTheFunderThatAgreesWithTheArticle() throws Exception {
        EUROPE_PMC_WIRE_MOCK.stubArticle("fixtures/articles/MED-36376909-fc001202.json");
        EUROPE_PMC_WIRE_MOCK.stubGrant("FC001202", "fixtures/grants/FC001202.json");

        String body = searchPublications("EXT_ID:36376909 SRC:MED", 1);

        Map<String, Object> crick = grant(body, "FC001202");
        assertEquals("resolved", crick.get("status"));
        assertNull(crick.get("reason"));
        assertEquals("Cancer Research UK", ((Map<?, ?>) crick.get("resolved")).get("funder"));
    }

    @Test
    void returnsMultipleGrantsWhenLookupMatchesDistinctGrantIds() throws Exception {
        EUROPE_PMC_WIRE_MOCK.stubArticle("fixtures/articles/MED-42062290-multiple-grants.json");
        EUROPE_PMC_WIRE_MOCK.stubGrant("10748", "fixtures/grants/10748-distinct-ids.json");

        String body = searchPublications("EXT_ID:42062290 SRC:MED", 1);

        Map<String, Object> lifeArc = grant(body, "10748");
        assertEquals("ambiguous", lifeArc.get("status"));
        assertEquals("multiple_grants", lifeArc.get("reason"));
    }

    @Test
    void returnsBadRequestWhenQueryIsMissing() throws Exception {
        mockMvc.perform(get("/publications"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("query is required"));
    }

    @Test
    void returnsBadRequestWhenQueryIsBlank() throws Exception {
        mockMvc.perform(get("/publications").param("query", "  "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("query is required"));
    }

    @Test
    void returnsBadRequestWhenLimitExceedsMax() throws Exception {
        mockMvc.perform(get("/publications").param("query", "mitochondria").param("limit", "1001"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("limit must be between 1 and 1000"));
    }

    @Test
    void returnsBadRequestWhenLimitIsBelowOne() throws Exception {
        mockMvc.perform(get("/publications").param("query", "mitochondria").param("limit", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("limit must be between 1 and 1000"));
    }

    @Test
    void returnsBadGatewayWhenArticlesApiFails() throws Exception {
        EUROPE_PMC_WIRE_MOCK.stubArticleError(500);

        mockMvc.perform(get("/publications").param("query", "mitochondria").param("limit", "1"))
                .andExpect(status().isBadGateway());
    }

    @Test
    void returnsBadGatewayWhenGrantsApiFails() throws Exception {
        EUROPE_PMC_WIRE_MOCK.stubGrantError(500);
        EUROPE_PMC_WIRE_MOCK.stubArticle("fixtures/articles/MED-42062290-blank-agency.json");

        mockMvc.perform(get("/publications").param("query", "EXT_ID:42062290 SRC:MED").param("limit", "1"))
                .andExpect(status().isBadGateway());
    }

    private String searchPublications(String query, int limit) throws Exception {
        return mockMvc.perform(get("/publications").param("query", query).param("limit", String.valueOf(limit)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
    }

    private static Map<String, Object> grant(String body, String grantId) {
        return grant(body, grantId, null);
    }

    private static Map<String, Object> grant(String body, String grantId, String agency) {
        List<Map<String, Object>> grants = JsonPath.read(body, "$.publications[0].grant");
        return grants.stream()
                .filter(g -> grantId.equals(g.get("grantId")))
                .filter(g -> agency == null || agency.equals(g.get("agency")))
                .findFirst()
                .orElseThrow(() -> new AssertionError("No grant " + grantId + " / " + agency + " in " + grants));
    }

    private static Map<String, Object> grantByAgency(String body, String agency) {
        List<Map<String, Object>> grants = JsonPath.read(body, "$.publications[0].grant");
        return grants.stream()
                .filter(g -> agency.equals(g.get("agency")))
                .findFirst()
                .orElseThrow(() -> new AssertionError("No grant for agency " + agency));
    }
}
