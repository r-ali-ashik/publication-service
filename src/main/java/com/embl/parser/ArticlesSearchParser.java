package com.embl.parser;

import com.embl.dto.article.Article;
import com.embl.dto.article.ArticleGrant;
import com.embl.dto.article.ArticlesSearchResult;
import com.embl.dto.article.Author;
import com.embl.dto.article.AuthorList;
import com.embl.dto.article.GrantsList;
import com.embl.dto.article.Journal;
import com.embl.dto.article.JournalInfo;
import com.embl.dto.article.ResultList;
import tools.jackson.databind.JsonNode;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class ArticlesSearchParser {

    public ArticlesSearchResult parse(JsonNode root) {
        ArticlesSearchResult result = new ArticlesSearchResult();
        if (root == null || !root.isObject()) {
            return result;
        }

        result.setVersion(JsonNodes.text(root, "version"));
        result.setHitCount(JsonNodes.longValue(root, "hitCount"));
        result.setNextCursorMark(JsonNodes.text(root, "nextCursorMark"));

        ResultList resultList = new ResultList();
        List<Article> articles = new ArrayList<>();
        for (JsonNode articleNode : JsonNodes.elements(JsonNodes.child(root, "resultList"), "result")) {
            if (articleNode.isObject()) {
                articles.add(parseArticle(articleNode));
            }
        }
        resultList.setResult(articles);
        result.setResultList(resultList);
        return result;
    }

    private Article parseArticle(JsonNode node) {
        Article article = new Article();
        article.setId(JsonNodes.text(node, "id"));
        article.setSource(JsonNodes.text(node, "source"));
        article.setPmid(JsonNodes.text(node, "pmid"));
        article.setDoi(JsonNodes.text(node, "doi"));
        article.setTitle(JsonNodes.text(node, "title"));
        article.setAuthorString(JsonNodes.text(node, "authorString"));
        article.setAuthorList(parseAuthorList(JsonNodes.child(node, "authorList")));
        article.setJournalInfo(parseJournalInfo(JsonNodes.child(node, "journalInfo")));
        article.setPubYear(JsonNodes.text(node, "pubYear"));
        article.setPageInfo(JsonNodes.text(node, "pageInfo"));
        article.setAbstractText(JsonNodes.text(node, "abstractText"));
        article.setGrantsList(parseGrantsList(JsonNodes.child(node, "grantsList")));
        article.setDateOfCompletion(JsonNodes.text(node, "dateOfCompletion"));
        article.setDateOfCreation(JsonNodes.text(node, "dateOfCreation"));
        article.setFirstIndexDate(JsonNodes.text(node, "firstIndexDate"));
        article.setDateOfRevision(JsonNodes.text(node, "dateOfRevision"));
        article.setElectronicPublicationDate(JsonNodes.text(node, "electronicPublicationDate"));
        article.setFirstPublicationDate(JsonNodes.text(node, "firstPublicationDate"));
        return article;
    }

    private AuthorList parseAuthorList(JsonNode node) {
        List<JsonNode> authorNodes = JsonNodes.elements(node, "author");
        if (authorNodes.isEmpty()) {
            return null;
        }
        AuthorList authorList = new AuthorList();
        List<Author> authors = new ArrayList<>(authorNodes.size());
        for (JsonNode authorNode : authorNodes) {
            if (authorNode.isObject()) {
                authors.add(parseAuthor(authorNode));
            }
        }
        authorList.setAuthor(authors);
        return authorList;
    }

    private Author parseAuthor(JsonNode node) {
        Author author = new Author();
        author.setFullName(JsonNodes.text(node, "fullName"));
        author.setFirstName(JsonNodes.text(node, "firstName"));
        author.setLastName(JsonNodes.text(node, "lastName"));
        author.setInitials(JsonNodes.text(node, "initials"));
        return author;
    }

    private JournalInfo parseJournalInfo(JsonNode node) {
        if (node == null || !node.isObject()) {
            return null;
        }
        JournalInfo journalInfo = new JournalInfo();
        journalInfo.setIssue(JsonNodes.text(node, "issue"));
        journalInfo.setVolume(JsonNodes.text(node, "volume"));
        journalInfo.setJournalIssueId(JsonNodes.longValue(node, "journalIssueId"));
        journalInfo.setDateOfPublication(JsonNodes.text(node, "dateOfPublication"));
        journalInfo.setMonthOfPublication(JsonNodes.longValue(node, "monthOfPublication"));
        journalInfo.setYearOfPublication(JsonNodes.longValue(node, "yearOfPublication"));
        journalInfo.setPrintPublicationDate(JsonNodes.text(node, "printPublicationDate"));
        journalInfo.setJournal(parseJournal(JsonNodes.child(node, "journal")));
        return journalInfo;
    }

    private Journal parseJournal(JsonNode node) {
        if (node == null || !node.isObject()) {
            return null;
        }
        Journal journal = new Journal();
        journal.setTitle(JsonNodes.text(node, "title"));
        journal.setMedlineAbbreviation(JsonNodes.text(node, "medlineAbbreviation"));
        journal.setIsoabbreviation(JsonNodes.text(node, "isoabbreviation"));
        journal.setNlmid(JsonNodes.text(node, "nlmid"));
        journal.setIssn(JsonNodes.text(node, "issn"));
        journal.setEssn(JsonNodes.text(node, "essn"));
        return journal;
    }

    private GrantsList parseGrantsList(JsonNode node) {
        List<JsonNode> grantNodes = JsonNodes.elements(node, "grant");
        if (grantNodes.isEmpty()) {
            return null;
        }
        GrantsList grantsList = new GrantsList();
        List<ArticleGrant> grants = new ArrayList<>(grantNodes.size());
        for (JsonNode grantNode : grantNodes) {
            if (grantNode.isObject()) {
                grants.add(parseArticleGrant(grantNode));
            }
        }
        grantsList.setGrant(grants);
        return grantsList;
    }

    private ArticleGrant parseArticleGrant(JsonNode node) {
        ArticleGrant grant = new ArticleGrant();
        grant.setGrantId(JsonNodes.text(node, "grantId"));
        grant.setAgency(JsonNodes.text(node, "agency"));
        grant.setAcronym(JsonNodes.text(node, "acronym"));
        grant.setOrderIn(JsonNodes.longValue(node, "orderIn"));
        return grant;
    }
}
