package com.embl.controller;

import com.embl.config.AppProperties;
import com.embl.dto.response.PublicationsResponseResDto;
import com.embl.exception.BadRequestException;
import com.embl.service.PublicationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class PublicationController {

    private final PublicationService publicationService;
    private final AppProperties appProperties;

    @GetMapping(value = "publications", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<PublicationsResponseResDto> publication(
            @RequestParam(required = false) String query,
            @RequestParam(required = false, defaultValue = "25") Integer limit,
            @RequestParam(required = false, defaultValue = "*") String cursor) {

        if (query == null || query.isBlank()) {
            throw new BadRequestException("query is required");
        }

        int maxLimit = appProperties.getSearch().getMaxLimit();
        if (limit == null || limit < 1 || limit > maxLimit) {
            throw new BadRequestException("limit must be between 1 and " + maxLimit);
        }

        PublicationsResponseResDto publicationsResponseDto = publicationService.search(query.trim(), limit, cursor);
        return ResponseEntity.ok(publicationsResponseDto);
    }
}
