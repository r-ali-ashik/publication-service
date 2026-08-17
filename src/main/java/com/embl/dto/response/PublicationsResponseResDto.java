package com.embl.dto.response;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.ALWAYS)
public class PublicationsResponseResDto {

    private String query;
    private Integer limit;
    private Integer returned;
    private Long europePmcHitCount;
    private Boolean hasMore;
    private String nextCursor;
    private List<PublicationResDto> publications;
    private List<FunderFrequencyResDto> funderFrequency;
    private List<ResolvedGrantResDto> grants;
}
