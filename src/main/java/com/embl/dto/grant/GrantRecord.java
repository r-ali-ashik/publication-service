package com.embl.dto.grant;

import lombok.Data;

@Data
public class GrantRecord {

    private Person person;
    private Grant grant;
    private Institution institution;
}
