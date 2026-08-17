package com.embl.parser;

import com.embl.dto.article.Article;
import com.embl.dto.article.ArticlesSearchResult;
import tools.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ArticlesSearchParserTest {

    private final ArticlesSearchParser parser = new ArticlesSearchParser();
    private final JsonMapper mapper = new JsonMapper();

    @Test
    void resultCanBeASingleObjectOrAnArray() throws Exception {
        ArticlesSearchResult single = parser.parse(mapper.readTree("""
                {
                  "hitCount": 1,
                  "resultList": {
                    "result": {
                      "id": "1",
                      "title": "Only one"
                    }
                  }
                }
                """));
        ArticlesSearchResult many = parser.parse(mapper.readTree("""
                {
                  "hitCount": 2,
                  "resultList": {
                    "result": [
                      { "id": "1", "title": "First" },
                      { "id": "2", "title": "Second" }
                    ]
                  }
                }
                """));

        assertEquals(1, single.getResultList().getResult().size());
        assertEquals("Only one", single.getResultList().getResult().get(0).getTitle());
        assertEquals(2, many.getResultList().getResult().size());
        assertEquals("Second", many.getResultList().getResult().get(1).getTitle());
    }

    @Test
    void authorAndGrantCanBeObjectOrArray() throws Exception {
        ArticlesSearchResult result = parser.parse(mapper.readTree("""
                {
                  "resultList": {
                    "result": [
                      {
                        "id": "1",
                        "authorList": {
                          "author": { "fullName": "Jane Doe" }
                        },
                        "grantsList": {
                          "grant": { "grantId": "G1", "agency": "Wellcome Trust" }
                        }
                      },
                      {
                        "id": "2",
                        "authorList": {
                          "author": [
                            { "fullName": "Jane Doe" },
                            { "firstName": "John", "lastName": "Smith" }
                          ]
                        },
                        "grantsList": {
                          "grant": [
                            { "grantId": "G1" },
                            { "grantId": "G2", "acronym": "WT" }
                          ]
                        }
                      }
                    ]
                  }
                }
                """));

        Article first = result.getResultList().getResult().get(0);
        Article second = result.getResultList().getResult().get(1);

        assertEquals(1, first.getAuthorList().getAuthor().size());
        assertEquals("Jane Doe", first.getAuthorList().getAuthor().get(0).getFullName());
        assertEquals("G1", first.getGrantsList().getGrant().get(0).getGrantId());

        assertEquals(2, second.getAuthorList().getAuthor().size());
        assertEquals("John", second.getAuthorList().getAuthor().get(1).getFirstName());
        assertEquals(2, second.getGrantsList().getGrant().size());
        assertEquals("WT", second.getGrantsList().getGrant().get(1).getAcronym());
    }

    @Test
    void missingOptionalFieldsDoNotFailParsing() throws Exception {
        ArticlesSearchResult result = parser.parse(mapper.readTree("""
                {
                  "nextCursorMark": "AoII",
                  "resultList": {
                    "result": {
                      "id": "1",
                      "source": "MED"
                    }
                  }
                }
                """));

        Article article = result.getResultList().getResult().get(0);
        assertEquals("AoII", result.getNextCursorMark());
        assertNull(result.getHitCount());
        assertEquals("1", article.getId());
        assertNull(article.getTitle());
        assertNull(article.getAuthorList());
        assertNull(article.getGrantsList());
        assertNull(article.getJournalInfo());
    }

    @Test
    void yearOfPublicationCanBeStringOrNumber() throws Exception {
        ArticlesSearchResult result = parser.parse(mapper.readTree("""
                {
                  "resultList": {
                    "result": {
                      "id": "1",
                      "journalInfo": {
                        "yearOfPublication": "2024",
                        "journal": { "title": "Nature" }
                      }
                    }
                  }
                }
                """));

        assertEquals(2024L, result.getResultList().getResult().get(0).getJournalInfo().getYearOfPublication());
        assertEquals("Nature", result.getResultList().getResult().get(0).getJournalInfo().getJournal().getTitle());
    }
}
