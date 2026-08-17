package com.embl.dto.grant;

import java.util.List;

import lombok.Data;

@Data
public class Grant {

    private String id;
    private List<String> alias;
    private String title;
    private Funder funder;
    private String startDate;
    private String endDate;
    private Amount amount;
}
