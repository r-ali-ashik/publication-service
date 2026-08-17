package com.embl.service;

import com.embl.component.ArticleClient;
import com.embl.component.GrantClassifier;
import com.embl.dto.article.Article;
import com.embl.dto.article.ArticleGrant;
import com.embl.dto.article.ArticlesSearchResult;
import com.embl.dto.article.Author;
import com.embl.dto.grant.GrantsSearchResult;
import com.embl.dto.response.*;
import com.embl.util.GrantIdNormaliser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
@Service
@RequiredArgsConstructor
public class PublicationService {

    private final ArticleClient articleClient;
    private final GrantService grantService;
    private final GrantClassifier grantClassifier;

    public PublicationsResponseResDto search(String query, Integer limit, String cursor) {

        ArticlesSearchResult articlesSearchResult = articleClient.search(query, limit, cursor);
        List<Article> articles = getArticles(articlesSearchResult);

        Set<String> uniqueGrantIds = getUniqueNormalisedGrantIds(articles);
        Map<String, GrantsSearchResult> grantSearchResultsMap = grantService.fetchAll(uniqueGrantIds);

        List<PublicationResDto> publications = new ArrayList<>(articles.size());

        for (Article article : articles) {
            List<ArticleGrant> articleGrants = getArticleGrants(article);
            List<GrantResDto> grants = new ArrayList<>(articleGrants.size());
            for (ArticleGrant articleGrant : articleGrants) {
                grants.add(grantClassifier.classifyGrant(articleGrant, grantSearchResultsMap));
            }
            publications.add(toPublication(article, grants));
        }

        boolean hasMore = articles.size() == limit
                && articlesSearchResult.getNextCursorMark() != null
                && !articlesSearchResult.getNextCursorMark().isBlank();

        long hitCount = articlesSearchResult.getHitCount() == null ? 0L : articlesSearchResult.getHitCount();
        log.info("query hits={} returned={} uniqueGrants={} hasMore={}",
                hitCount, publications.size(), uniqueGrantIds.size(), hasMore);

        return new PublicationsResponseResDto(
                query,
                limit,
                publications.size(),
                hitCount,
                hasMore,
                articlesSearchResult.getNextCursorMark(),
                publications,
                funderFrequency(publications),
                resolvedGrants(publications)
        );
    }

    private Set<String> getUniqueNormalisedGrantIds(List<Article> articles) {
        Set<String> ids = new LinkedHashSet<>();
        for (ArticleGrant grant : getArticleGrants(articles)) {
            String normalised = GrantIdNormaliser.normalise(grant.getGrantId());
            if (normalised != null) {
                ids.add(normalised);
            }
        }
        return ids;
    }

    private List<Article> getArticles(ArticlesSearchResult result) {
        if (result == null || result.getResultList() == null || result.getResultList().getResult() == null) {
            return List.of();
        }
        return result.getResultList().getResult();
    }

    private List<ArticleGrant> getArticleGrants(List<Article> articles) {
        List<ArticleGrant> grants = new ArrayList<>();
        for (Article article : articles) {
            grants.addAll(getArticleGrants(article));
        }
        return grants;
    }

    private List<ArticleGrant> getArticleGrants(Article article) {
        if (article == null || article.getGrantsList() == null || article.getGrantsList().getGrant() == null) {
            return List.of();
        }
        return article.getGrantsList().getGrant();
    }

    private PublicationResDto toPublication(Article article, List<GrantResDto> grants) {
        return new PublicationResDto(
                article.getSource(),
                article.getId(),
                article.getPmid(),
                article.getDoi(),
                article.getTitle(),
                authors(article),
                journal(article),
                publishedOn(article),
                article.getAbstractText(),
                List.copyOf(grants)
        );
    }

    private List<String> authors(Article article) {
        if (article.getAuthorList() != null && article.getAuthorList().getAuthor() != null) {
            List<String> fromList = article.getAuthorList().getAuthor().stream()
                    .map(this::authorName)
                    .filter(Objects::nonNull)
                    .toList();
            if (!fromList.isEmpty()) {
                return fromList;
            }
        }
        if (article.getAuthorString() == null) {
            return List.of();
        }
        return Arrays.stream(article.getAuthorString().split(","))
                .map(String::trim)
                .filter(name -> !name.isEmpty())
                .toList();
    }

    private String authorName(Author author) {
        if (author.getFullName() != null && !author.getFullName().isBlank()) {
            return author.getFullName();
        }
        String composed = Stream.of(author.getFirstName(), author.getLastName())
                .filter(Objects::nonNull)
                .collect(Collectors.joining(" "));
        return composed.isBlank() ? null : composed;
    }

    private String journal(Article article) {
        if (article.getJournalInfo() == null || article.getJournalInfo().getJournal() == null) {
            return null;
        }
        return article.getJournalInfo().getJournal().getTitle();
    }

    private String publishedOn(Article article) {
        if (article.getFirstPublicationDate() != null) {
            return article.getFirstPublicationDate();
        }
        if (article.getPubYear() != null) {
            return article.getPubYear();
        }
        if (article.getJournalInfo() != null && article.getJournalInfo().getYearOfPublication() != null) {
            return String.valueOf(article.getJournalInfo().getYearOfPublication());
        }
        return null;
    }

    private List<FunderFrequencyResDto> funderFrequency(List<PublicationResDto> publications) {
        Map<String, int[]> counts = new LinkedHashMap<>();
        for (PublicationResDto publication : publications) {
            if (publication.getGrant() == null) {
                continue;
            }
            for (GrantResDto grantResDto : publication.getGrant()) {
                String name = funderName(grantResDto);
                if (name == null) {
                    continue;
                }
                int[] pair = counts.computeIfAbsent(name, ignored -> new int[2]);
                pair[0]++;
                if ("resolved".equals(grantResDto.getStatus())) {
                    pair[1]++;
                }
            }
        }
        List<FunderFrequencyResDto> frequency = new ArrayList<>();
        counts.forEach((name, pair) -> frequency.add(new FunderFrequencyResDto(name, pair[0], pair[1])));
        frequency.sort(Comparator
                .comparingInt(FunderFrequencyResDto::getAssociationCount)
                .reversed()
                .thenComparing(FunderFrequencyResDto::getName, String.CASE_INSENSITIVE_ORDER));
        return List.copyOf(frequency);
    }

    private List<ResolvedGrantResDto> resolvedGrants(List<PublicationResDto> publications) {
        Map<String, ResolvedGrantResDto> byId = new LinkedHashMap<>();
        for (PublicationResDto publication : publications) {
            if (publication.getGrant() == null) {
                continue;
            }
            String publicationId = publicationId(publication);
            for (GrantResDto association : publication.getGrant()) {
                if (!"resolved".equals(association.getStatus()) || association.getResolved() == null) {
                    continue;
                }
                GrantRecordResDto resolved = association.getResolved();
                String grantId = resolved.getId();
                ResolvedGrantResDto existing = byId.get(grantId);
                if (existing == null) {
                    List<String> publicationIds = new ArrayList<>();
                    if (publicationId != null) {
                        publicationIds.add(publicationId);
                    }
                    byId.put(grantId, toResolved(resolved, publicationIds));
                } else if (publicationId != null && !existing.getPublicationIds().contains(publicationId)) {
                    List<String> publicationIds = new ArrayList<>(existing.getPublicationIds());
                    publicationIds.add(publicationId);
                    byId.put(grantId, toResolved(resolved, publicationIds));
                }
            }
        }
        return List.copyOf(byId.values());
    }

    private String funderName(GrantResDto association) {
        if ("resolved".equals(association.getStatus())
                && association.getResolved() != null
                && association.getResolved().getFunder() != null
                && !association.getResolved().getFunder().isBlank()) {
            return association.getResolved().getFunder();
        }
        if (association.getAgency() != null && !association.getAgency().isBlank()) {
            return association.getAgency();
        }
        return null;
    }

    private String publicationId(PublicationResDto publication) {
        if (publication.getSource() == null || publication.getId() == null) {
            return publication.getId();
        }
        return publication.getSource() + ":" + publication.getId();
    }

    private ResolvedGrantResDto toResolved(GrantRecordResDto resolved, List<String> publicationIds) {
        return new ResolvedGrantResDto(
                resolved.getId(),
                resolved.getAliases(),
                resolved.getTitle(),
                resolved.getFunder(),
                resolved.getFundRefId(),
                resolved.getStartDate(),
                resolved.getEndDate(),
                resolved.getAmount(),
                resolved.getInstitution(),
                resolved.getInstitutionRor(),
                resolved.getInvestigators(),
                List.copyOf(publicationIds)
        );
    }
}
