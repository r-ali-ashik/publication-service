package com.embl.dto.article;

import lombok.Data;

@Data
public class Journal {

    private String title;
    private String medlineAbbreviation;
    private String isoabbreviation;
    private String nlmid;
    private String issn;
    private String essn;
}
