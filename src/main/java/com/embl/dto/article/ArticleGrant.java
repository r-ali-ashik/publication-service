package com.embl.dto.article;

import lombok.Data;

@Data
public class ArticleGrant {

    private String grantId;
    private String agency;
    private String acronym;
    private Long orderIn;
}
