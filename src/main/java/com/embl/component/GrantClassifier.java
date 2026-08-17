package com.embl.component;

import com.embl.dto.article.ArticleGrant;
import com.embl.dto.grant.*;
import com.embl.dto.response.AmountResDto;
import com.embl.dto.response.GrantCandidateResDto;
import com.embl.dto.response.GrantRecordResDto;
import com.embl.dto.response.GrantResDto;
import com.embl.util.GrantIdNormaliser;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;


@Component
public class GrantClassifier {

    public GrantResDto classifyGrant(ArticleGrant articleGrant,
                                     Map<String, GrantsSearchResult> grantsSearchResultMap) {

        String grantId = articleGrant == null ? null : articleGrant.getGrantId();
        String agency = articleGrant == null ? null : articleGrant.getAgency();
        String acronym = articleGrant == null ? null : articleGrant.getAcronym();

        String normalisedGrantId = GrantIdNormaliser.normalise(grantId);
        if (normalisedGrantId == null) {
            return new GrantResDto("unresolved", "missing_grant_id", grantId, agency, acronym, null, null);
        }

        GrantsSearchResult searchResult = grantsSearchResultMap == null ? null : grantsSearchResultMap.get(normalisedGrantId);
        return classifyGrant(grantId, agency, acronym, normalisedGrantId, searchResult);
    }

    private GrantResDto classifyGrant(String grantId, String agency, String acronym, String normalisedGrantId,
                                      GrantsSearchResult searchResult) {

        List<MatchedGrant> matchingGrants = getMatchingRecordsByIdAndAlias(normalisedGrantId, searchResult);
        if (matchingGrants.isEmpty()) {
            return new GrantResDto("unresolved", "no_grist_record", grantId, agency, acronym, null, null);
        }

        List<MatchedGrant> mergedByGrantAndFunder = mergeByGrantAndFunder(matchingGrants);

        Map<String, List<MatchedGrant>> byGrantId = groupByGrantId(mergedByGrantAndFunder);
        if (byGrantId.size() > 1) {
            return new GrantResDto("ambiguous", "multiple_grants", grantId, agency, acronym, null, candidates(mergedByGrantAndFunder));
        }

        List<MatchedGrant> sameGrant = byGrantId.values().iterator().next();

        MatchedGrant agreed = sameGrant.stream()
                .filter(record -> agencyAgrees(agency, record))
                .findFirst()
                .orElse(null);
        if (agreed != null) {
            MatchedGrant merged = mergeInvestigators(sameGrant, agreed);
            return new GrantResDto("resolved", null, grantId, agency, acronym, toDto(merged), null);
        }

        return new GrantResDto("ambiguous", "funder_mismatch", grantId, agency, acronym, null, candidates(sameGrant));
    }


    private List<MatchedGrant> getMatchingRecordsByIdAndAlias(String normalisedId, GrantsSearchResult searchResult) {
        if (searchResult == null || searchResult.getRecordList() == null || searchResult.getRecordList().getRecord() == null) {
            return List.of();
        }
        List<MatchedGrant> matching = new ArrayList<>();
        for (GrantRecord grantRecord : searchResult.getRecordList().getRecord()) {
            MatchedGrant matched = toMatchedGrant(grantRecord);
            if (matched != null && matches(normalisedId, matched)) {
                matching.add(matched);
            }
        }
        return matching;
    }

    private MatchedGrant toMatchedGrant(GrantRecord grantRecord) {
        if (grantRecord == null || grantRecord.getGrant() == null) {
            return null;
        }
        var grant = grantRecord.getGrant();
        Funder funder = grant.getFunder();
        Institution institution = grantRecord.getInstitution();
        AmountResDto amount = null;
        if (grant.getAmount() != null) {
            amount = new AmountResDto(grant.getAmount().getValue(), grant.getAmount().getCurrency());
        }
        return new MatchedGrant(
                grant.getId(),
                grant.getAlias() == null ? List.of() : List.copyOf(grant.getAlias()),
                grant.getTitle(),
                funder == null ? null : funder.getName(),
                funder == null ? null : funder.getPubMedSearchTerm(),
                funder == null ? null : funder.getFundRefId(),
                grant.getStartDate(),
                grant.getEndDate(),
                amount,
                institution == null ? null : institution.getName(),
                institution == null ? null : institution.getRorId(),
                investigatorNames(grantRecord.getPerson())
        );
    }

    private List<String> investigatorNames(Person person) {
        if (person == null) {
            return List.of();
        }
        String composed = Stream.of(person.getGivenName(), person.getFamilyName())
                .filter(Objects::nonNull)
                .collect(Collectors.joining(" "));
        String name = composed.isBlank() ? person.getFullName() : composed;
        return name == null || name.isBlank() ? List.of() : List.of(name);
    }

    private boolean matches(String normalised, MatchedGrant record) {
        if (normalised.equals(record.grantId())) {
            return true;
        }
        return record.aliases() != null && record.aliases().contains(normalised);
    }

    private List<MatchedGrant> mergeByGrantAndFunder(List<MatchedGrant> records) {
        Map<String, MatchedGrant> unique = new LinkedHashMap<>();
        for (MatchedGrant record : records) {
            String key = nullToEmpty(record.grantId()) + '\u0000' + nullToEmpty(record.funderName());
            unique.merge(key, record, this::mergeInvestigatorsPair);
        }
        return new ArrayList<>(unique.values());
    }

    private Map<String, List<MatchedGrant>> groupByGrantId(List<MatchedGrant> records) {
        Map<String, List<MatchedGrant>> grouped = new LinkedHashMap<>();
        for (MatchedGrant record : records) {
            grouped.computeIfAbsent(nullToEmpty(record.grantId()), ignored -> new ArrayList<>()).add(record);
        }
        return grouped;
    }

    private boolean agencyAgrees(String agency, MatchedGrant record) {
        if (agency == null || agency.isBlank()) {
            return true;
        }
        Set<String> reported = tokens(agency);
        Set<String> funder = tokens(record.funderName());
        funder.addAll(tokens(record.pubMedSearchTerm()));
        for (String reportedToken : reported) {
            for (String funderToken : funder) {
                if (reportedToken.equalsIgnoreCase(funderToken)) {
                    return true;
                }
            }
        }
        return false;
    }

    private Set<String> tokens(String value) {
        Set<String> tokens = new LinkedHashSet<>();
        if (value == null || value.isBlank()) {
            return tokens;
        }
        for (String part : value.split("\\|")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                tokens.add(trimmed);
            }
        }
        return tokens;
    }

    private MatchedGrant mergeInvestigators(List<MatchedGrant> records, MatchedGrant canonical) {
        LinkedHashSet<String> investigators = new LinkedHashSet<>();
        for (MatchedGrant record : records) {
            if (record.investigators() != null) {
                investigators.addAll(record.investigators());
            }
        }
        return canonical.withInvestigators(List.copyOf(investigators));
    }

    private MatchedGrant mergeInvestigatorsPair(MatchedGrant left, MatchedGrant right) {
        LinkedHashSet<String> investigators = new LinkedHashSet<>();
        if (left.investigators() != null) {
            investigators.addAll(left.investigators());
        }
        if (right.investigators() != null) {
            investigators.addAll(right.investigators());
        }
        return left.withInvestigators(List.copyOf(investigators));
    }

    private GrantRecordResDto toDto(MatchedGrant record) {
        return new GrantRecordResDto(
                record.grantId(),
                record.aliases(),
                record.title(),
                record.funderName(),
                record.fundRefId(),
                record.startDate(),
                record.endDate(),
                record.amount(),
                record.institutionName(),
                record.institutionRor(),
                record.investigators()
        );
    }

    private List<GrantCandidateResDto> candidates(List<MatchedGrant> records) {
        List<GrantCandidateResDto> candidates = new ArrayList<>();
        for (MatchedGrant record : records) {
            candidates.add(new GrantCandidateResDto(record.grantId(), record.funderName(), record.title()));
        }
        return List.copyOf(candidates);
    }

    private static String nullToEmpty(String value) {
        return Objects.toString(value, "");
    }

    private record MatchedGrant(
            String grantId,
            List<String> aliases,
            String title,
            String funderName,
            String pubMedSearchTerm,
            String fundRefId,
            String startDate,
            String endDate,
            AmountResDto amount,
            String institutionName,
            String institutionRor,
            List<String> investigators
    ) {
        private MatchedGrant withInvestigators(List<String> investigators) {
            return new MatchedGrant(
                    grantId,
                    aliases,
                    title,
                    funderName,
                    pubMedSearchTerm,
                    fundRefId,
                    startDate,
                    endDate,
                    amount,
                    institutionName,
                    institutionRor,
                    investigators
            );
        }
    }
}
