# Publication Service

Java 17 / Spring Boot REST API. Search Europe PMC, look up reported grants in Grist, classify each one as resolved, unresolved, or ambiguous.

## Build, test, run

Needs **JDK 17** and Maven, or Docker.

```bash
mvn clean test
mvn -DskipTests package
java -jar target/publication-service.jar
```

```bash
docker build -t publication-service .
docker run --rm -p 8080:8080 publication-service
```

## Example request

```bash
curl -sG 'http://localhost:8080/publications' \
  --data-urlencode "query=Parkinson's disease AND mitochondrial dysfunction" \
  --data-urlencode 'limit=25'
```

Next page — `cursor` is `nextCursor` from the previous response:

```bash
curl -sG 'http://localhost:8080/publications' \
  --data-urlencode "query=Parkinson's disease AND mitochondrial dysfunction" \
  --data-urlencode 'limit=25' \
  --data-urlencode "cursor=$NEXT_CURSOR"
```

### Query parameters

| Parameter | Rule |
| --- | --- |
| `query` | Required. Passed as-is to Europe PMC. |
| `limit` | Optional. Default **25**, min 1, max **1000**. One Articles call (`pageSize=limit`). |
| `cursor` | Optional. Europe PMC `cursorMark`. Leave it off (or `*`) for the first page. |

### HTTP status

| Status | When |
| --- | --- |
| 200 | Articles search worked. Unresolved/ambiguous grants are still 200. |
| 400 | Blank query, or `limit` missing/invalid/out of range. |
| 502 | Articles or Grants API HTTP error. |
| 504 | Articles or Grants API timed out. |

A miss in Grist (empty payload, no Id/Alias match) does **not** fail the search — that grant is `unresolved` / `no_grist_record`. A Grants HTTP error or timeout fails the whole request.

## Design decisions

- **One Articles call per request.** `pageSize=limit`. Next page is another client call with `cursor`.
- **Pass-through cursor.** We return Articles `nextCursorMark` and send it back as `cursorMark`.
- **Unique normalised grant IDs, then Grist.** Same ID across papers is one Grants call. Agency-only rows skip Grist.
- **Configurable thread pool for Grist.** Articles is sequential. Unique grant IDs go out in parallel on a shared `grantApiExecutor` (`GRANT_API_POOL_SIZE` default 8, `GRANT_API_QUEUE_CAPACITY` default 256, `GRANT_API_TIMEOUT_MS` default 4s). One Grants HTTP error or timeout fails the whole search.
- **Don't bind Europe PMC JSON straight to POJOs.** We can't trust the shape — same field (`Alias`, `Record`, `result`, `author`, `grant`, `HitCount`) comes back as a string, number, object, or array. Clients read a `JsonNode`; `JsonNodes` pulls values out safely, then we copy into DTOs.
- **`resultType=core`** on both APIs. Articles `lite` has no `grantsList`; Grist `lite` has no `Alias`.
- **No `sort`.** Keep Europe PMC's default order.
- **Publication identity** is `source:id` (e.g. `MED:42062290`). PMID is not unique across sources.

## Grant matching strategy

Normalisation is **lookup-only**. JSON `grantId` stays the original publisher string.

1. Trim; strip leading `No.` / `No` / `#`; strip a trailing `.` only.
2. Do **not** strip `/`. `MC_UU_00028/7` stays as-is (`gid:MC_UU_00028` is HitCount 0).
3. Query `gid:{normalised}`.
4. Join: normalised id equals `Grant.Id` or is in `Grant.Alias`.
5. Collapse Grist rows on `(Grant.Id, Funder.Name)` — HitCount 3 for Wellcome `224486` is three PIs, one grant.
6. Compare reported `agency` to `Funder.Name` / `pubMedSearchTerm`, case-insensitive, split `RCUK | BBSRC` on `|`. Blank agency counts as a match.

| Condition | `status` | `reason` |
| --- | --- | --- |
| No `grantId` | unresolved | `missing_grant_id` |
| Grist empty after join | unresolved | `no_grist_record` |
| One Grant.Id and agency agrees (or agency blank) | resolved | — |
| ID hits, funder disagrees (e.g. `10748` LifeArc vs CRUK) | ambiguous | `funder_mismatch` |
| Several distinct Grant.Ids | ambiguous | `multiple_grants` |

Checked against live messy IDs: PMID 40998690 (`220257/Z/20/Z.`), 41804872 (`#217150/Z/19/Z`), 42174197 (`No. 81991523`), 42062290 (MRC `/7`, Wellcome co-PIs, BBSRC miss, NIHR agency-only, LifeArc `10748`).

## Operational notes

| Setting | Env var | Default |
| --- | --- | --- |
| Articles base | `ARTICLE_API_URL` | `https://www.ebi.ac.uk/europepmc/webservices/rest/search` |
| Grist base | `GRANT_API_URL` | `https://www.ebi.ac.uk/europepmc/GristAPI/rest/get` |
| HTTP read timeout | `HTTP_TIMEOUT_MS` | `4000` |
| Grist per-call timeout | `GRANT_API_TIMEOUT_MS` | `4000` |
| Grist pool size | `GRANT_API_POOL_SIZE` | `8` |
| Grist queue | `GRANT_API_QUEUE_CAPACITY` | `256` |
| Max `limit` | — | `1000` |

Articles `page=` does not work — we use `cursorMark` only.

Grist only accepts path-style URLs (`/get/query=gid:…&resultType=core&format=json`). A `?query=` query string returns 404.

## Tests

No live EBI calls. WireMock serves captured Articles and Grist JSON.

- Grant ID normalisation (trailing `.`, `#`, `No.`, MRC `/7` left alone)
- Classifier: MRC resolved; Wellcome `224486` three PIs → one resolved; BBSRC empty; NIHR no id; `10748` funder mismatch; alias `A10748`; blank / `\|`-separated agency; several Grant.Ids
- `GET /publications` 400/502 and 200 envelope

## Review of my solution

**Strength.** Every association is classified and returned. Join is id then funder, with PI collapse, so Wellcome co-PIs resolve and LifeArc `10748` does not silently become CRUK.

**With more time.** Isolate Grist failures per grant instead of failing the search, add a Wellcome stem-after-slash fallback, HMAC the cursor, and cache Grist across requests (still keyed by normalised id). I'd also add more tests, including unit tests.

**Production-validation assumption.** That `resultType=core` keeps the shapes we saw (single-or-array `Record` / `grant`, string `HitCount`, `Alias` on core), and that `gid:` plus Alias is still the right join — Grist still does not return PMIDs.

**Accepted technical debt.** Cursor is the raw Solr mark; funder frequency is per window; no OpenAPI spec; no retry policy.

## AI usage

I used AI for documentation, tests, reviewing the code and logic, and for analysing the requirements and the external APIs.
