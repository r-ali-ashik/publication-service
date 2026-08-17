package com.embl.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FunderFrequencyResDto {

    private String name;
    private int associationCount;
    private int resolvedCount;
}
