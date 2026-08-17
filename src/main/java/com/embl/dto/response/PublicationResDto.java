package com.embl.dto.response;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PublicationResDto {

    private String source;
    private String id;
    private String pmid;
    private String doi;
    private String title;
    private List<String> authors;
    private String journal;
    private String publishedOn;
    @JsonProperty("abstract")
    private String publicationAbstract;
    @JsonProperty("grant")
    private List<GrantResDto> grant;
}
