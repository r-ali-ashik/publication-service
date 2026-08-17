package com.embl.parser;

import com.embl.dto.grant.Amount;
import com.embl.dto.grant.Funder;
import com.embl.dto.grant.Grant;
import com.embl.dto.grant.GrantRecord;
import com.embl.dto.grant.GrantsSearchResult;
import com.embl.dto.grant.Institution;
import com.embl.dto.grant.Person;
import com.embl.dto.grant.RecordList;
import tools.jackson.databind.JsonNode;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class GrantsSearchParser {

    public GrantsSearchResult parse(JsonNode root) {
        GrantsSearchResult result = new GrantsSearchResult();
        if (root == null || !root.isObject()) {
            return result;
        }

        result.setHitCount(JsonNodes.text(root, "HitCount", "hitCount"));

        RecordList recordList = new RecordList();
        List<GrantRecord> records = new ArrayList<>();
        JsonNode recordListNode = JsonNodes.child(root, "RecordList", "recordList");
        for (JsonNode recordNode : JsonNodes.elements(recordListNode, "Record", "record")) {
            if (recordNode.isObject()) {
                records.addAll(parseRecords(recordNode));
            }
        }
        recordList.setRecord(records);
        result.setRecordList(recordList);
        return result;
    }

    private List<GrantRecord> parseRecords(JsonNode node) {
        Grant grant = parseGrant(JsonNodes.child(node, "Grant", "grant"));
        Institution institution = parseInstitution(JsonNodes.child(node, "Institution", "institution"));
        List<JsonNode> people = JsonNodes.elements(node, "Person", "person");

        List<GrantRecord> records = new ArrayList<>();
        if (people.isEmpty()) {
            records.add(grantRecord(null, grant, institution));
            return records;
        }
        for (JsonNode personNode : people) {
            Person person = personNode.isObject() ? parsePerson(personNode) : null;
            records.add(grantRecord(person, grant, institution));
        }
        return records;
    }

    private GrantRecord grantRecord(Person person, Grant grant, Institution institution) {
        GrantRecord record = new GrantRecord();
        record.setPerson(person);
        record.setGrant(grant);
        record.setInstitution(institution);
        return record;
    }

    private Grant parseGrant(JsonNode node) {
        if (node == null || !node.isObject()) {
            return null;
        }
        Grant grant = new Grant();
        grant.setId(JsonNodes.text(node, "Id", "id"));
        grant.setAlias(JsonNodes.texts(node, "Alias", "alias"));
        grant.setTitle(JsonNodes.text(node, "Title", "title"));
        grant.setFunder(parseFunder(JsonNodes.child(node, "Funder", "funder")));
        grant.setStartDate(JsonNodes.text(node, "StartDate", "startDate"));
        grant.setEndDate(JsonNodes.text(node, "EndDate", "endDate"));
        grant.setAmount(parseAmount(JsonNodes.child(node, "Amount", "amount")));
        return grant;
    }

    private Funder parseFunder(JsonNode node) {
        if (node == null || !node.isObject()) {
            return null;
        }
        Funder funder = new Funder();
        funder.setName(JsonNodes.text(node, "Name", "name"));
        funder.setPubMedSearchTerm(JsonNodes.text(node, "pubMedSearchTerm", "PubMedSearchTerm"));
        funder.setFundRefId(JsonNodes.text(node, "FundRefID", "fundRefId", "FundRefId"));
        return funder;
    }

    private Institution parseInstitution(JsonNode node) {
        if (node == null || !node.isObject()) {
            return null;
        }
        Institution institution = new Institution();
        institution.setName(JsonNodes.text(node, "Name", "name"));
        institution.setRorId(JsonNodes.text(node, "RORID", "rorId", "RorId"));
        return institution;
    }

    private Person parsePerson(JsonNode node) {
        Person person = new Person();
        person.setGivenName(JsonNodes.text(node, "GivenName", "givenName"));
        person.setFamilyName(JsonNodes.text(node, "FamilyName", "familyName"));
        person.setFullName(JsonNodes.text(node, "FullName", "fullName"));
        return person;
    }

    private Amount parseAmount(JsonNode node) {
        if (node == null || !node.isObject()) {
            return null;
        }
        Amount amount = new Amount();
        amount.setValue(JsonNodes.doubleValue(node, "value", "Value"));
        amount.setCurrency(JsonNodes.text(node, "Currency", "currency"));
        return amount;
    }
}
