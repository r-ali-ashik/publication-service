package com.embl.dto.article;

import lombok.Data;

@Data
public class ArticlesSearchResult {

    private String version;
    private Long hitCount;
    private String nextCursorMark;
    private ResultList resultList;
}
