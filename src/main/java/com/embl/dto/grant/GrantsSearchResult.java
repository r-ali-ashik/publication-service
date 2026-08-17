package com.embl.dto.grant;

import lombok.Data;

@Data
public class GrantsSearchResult {

    private String hitCount;
    private RecordList recordList;
}
