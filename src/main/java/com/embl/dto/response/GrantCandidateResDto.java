package com.embl.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class GrantCandidateResDto {

    private String id;
    private String funder;
    private String title;
}
