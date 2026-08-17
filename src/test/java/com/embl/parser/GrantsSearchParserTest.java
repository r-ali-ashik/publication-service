package com.embl.parser;

import com.embl.dto.grant.Grant;
import com.embl.dto.grant.GrantRecord;
import com.embl.dto.grant.GrantsSearchResult;
import tools.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class GrantsSearchParserTest {

    private final GrantsSearchParser parser = new GrantsSearchParser();
    private final JsonMapper mapper = new JsonMapper();

    @Test
    void aliasCanBeAString() throws Exception {
        GrantsSearchResult result = parser.parse(mapper.readTree("""
                {
                  "HitCount": "1",
                  "RecordList": {
                    "Record": {
                      "Grant": {
                        "Id": "WT-098765",
                        "Alias": "WT098765"
                      }
                    }
                  }
                }
                """));

        Grant grant = result.getRecordList().getRecord().get(0).getGrant();
        assertEquals("WT-098765", grant.getId());
        assertEquals(1, grant.getAlias().size());
        assertEquals("WT098765", grant.getAlias().get(0));
    }

    @Test
    void aliasCanBeAnArray() throws Exception {
        GrantsSearchResult result = parser.parse(mapper.readTree("""
                {
                  "RecordList": {
                    "Record": {
                      "Grant": {
                        "Id": "WT-098765",
                        "Alias": ["WT098765", "098765"]
                      }
                    }
                  }
                }
                """));

        assertEquals(
                java.util.List.of("WT098765", "098765"),
                result.getRecordList().getRecord().get(0).getGrant().getAlias()
        );
    }

    @Test
    void recordCanBeASingleObjectOrAnArray() throws Exception {
        GrantsSearchResult single = parser.parse(mapper.readTree("""
                {
                  "RecordList": {
                    "Record": {
                      "Grant": { "Id": "G1" }
                    }
                  }
                }
                """));
        GrantsSearchResult many = parser.parse(mapper.readTree("""
                {
                  "RecordList": {
                    "Record": [
                      { "Grant": { "Id": "G1" } },
                      { "Grant": { "Id": "G2" } }
                    ]
                  }
                }
                """));

        assertEquals(1, single.getRecordList().getRecord().size());
        assertEquals(2, many.getRecordList().getRecord().size());
        assertEquals("G2", many.getRecordList().getRecord().get(1).getGrant().getId());
    }

    @Test
    void personArrayProducesOneRecordPerPerson() throws Exception {
        GrantsSearchResult result = parser.parse(mapper.readTree("""
                {
                  "RecordList": {
                    "Record": {
                      "Person": [
                        { "GivenName": "Jane", "FamilyName": "Doe" },
                        { "FullName": "John Smith" }
                      ],
                      "Grant": { "Id": "G1" }
                    }
                  }
                }
                """));

        assertEquals(2, result.getRecordList().getRecord().size());
        GrantRecord first = result.getRecordList().getRecord().get(0);
        GrantRecord second = result.getRecordList().getRecord().get(1);
        assertEquals("Jane", first.getPerson().getGivenName());
        assertEquals("John Smith", second.getPerson().getFullName());
        assertEquals("G1", first.getGrant().getId());
        assertEquals("G1", second.getGrant().getId());
    }

    @Test
    void amountValueCanBeStringOrNumber() throws Exception {
        GrantsSearchResult result = parser.parse(mapper.readTree("""
                {
                  "RecordList": {
                    "Record": [
                      {
                        "Grant": {
                          "Id": "G1",
                          "Amount": { "value": "250000", "Currency": "GBP" }
                        }
                      },
                      {
                        "Grant": {
                          "Id": "G2",
                          "Amount": { "value": 1000.5, "currency": "EUR" }
                        }
                      }
                    ]
                  }
                }
                """));

        assertEquals(250000.0, result.getRecordList().getRecord().get(0).getGrant().getAmount().getValue());
        assertEquals("GBP", result.getRecordList().getRecord().get(0).getGrant().getAmount().getCurrency());
        assertEquals(1000.5, result.getRecordList().getRecord().get(1).getGrant().getAmount().getValue());
        assertEquals("EUR", result.getRecordList().getRecord().get(1).getGrant().getAmount().getCurrency());
    }

    @Test
    void missingOptionalFieldsAreLeftEmpty() throws Exception {
        GrantsSearchResult result = parser.parse(mapper.readTree("""
                {
                  "HitCount": 0,
                  "RecordList": {
                    "Record": {
                      "Grant": { "Id": "G1" }
                    }
                  }
                }
                """));

        GrantRecord record = result.getRecordList().getRecord().get(0);
        assertEquals("0", result.getHitCount());
        assertEquals("G1", record.getGrant().getId());
        assertNotNull(record.getGrant().getAlias());
        assertEquals(0, record.getGrant().getAlias().size());
        assertNull(record.getPerson());
        assertNull(record.getInstitution());
        assertNull(record.getGrant().getFunder());
        assertNull(record.getGrant().getAmount());
    }

    @Test
    void nullOrNonObjectRootYieldsEmptyResult() {
        GrantsSearchResult fromNull = parser.parse(null);
        assertNull(fromNull.getRecordList());

        GrantsSearchResult fromArray = parser.parse(mapper.createArrayNode());
        assertNull(fromArray.getRecordList());
    }
}
