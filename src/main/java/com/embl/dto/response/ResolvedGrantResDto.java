package com.embl.dto.response;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ResolvedGrantResDto {

    private String id;
    private List<String> aliases;
    private String title;
    private String funder;
    private String fundRefId;
    private String startDate;
    private String endDate;
    private AmountResDto amount;
    private String institution;
    private String institutionRor;
    private List<String> investigators;
    private List<String> publicationIds;
}
