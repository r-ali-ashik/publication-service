package com.embl.dto.article;

import lombok.Data;

@Data
public class Article {

    private String id;
    private String source;
    private String pmid;
    private String doi;
    private String title;
    private String authorString;
    private AuthorList authorList;
    private JournalInfo journalInfo;
    private String pubYear;
    private String pageInfo;
    private String abstractText;
    private GrantsList grantsList;
    private String dateOfCompletion;
    private String dateOfCreation;
    private String firstIndexDate;
    private String dateOfRevision;
    private String electronicPublicationDate;
    private String firstPublicationDate;
}
