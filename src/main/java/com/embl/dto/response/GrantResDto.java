package com.embl.dto.response;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonPropertyOrder({
        "status",
        "reason",
        "grantId",
        "agency",
        "acronym"
})
public class GrantResDto {

    private String status;
    private String reason;
    private String grantId;
    private String agency;
    private String acronym;
    private GrantRecordResDto resolved;
    private List<GrantCandidateResDto> candidates;
}
