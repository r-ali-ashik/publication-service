package com.embl.dto.article;

import lombok.Data;

@Data
public class JournalInfo {

    private String issue;
    private String volume;
    private Long journalIssueId;
    private String dateOfPublication;
    private Long monthOfPublication;
    private Long yearOfPublication;
    private String printPublicationDate;
    private Journal journal;
}
