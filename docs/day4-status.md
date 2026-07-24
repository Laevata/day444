# Day 4 status — supply chain & Definition of Done

## Supply-chain snapshot

- `./mvnw dependency:tree` listed **93 resolved dependency entries** under the project artifact (`94` lines if you count the root `com.fx:fx-app-spring` line itself).
- One useful transitive trace: `org.apache.tomcat.embed:tomcat-embed-el:10.1.30` is pulled in by `org.springframework.boot:spring-boot-starter-validation:3.3.4`.
- Another useful transitive trace: `com.vaadin.external.google:android-json:0.0.20131108.vaadin1` is pulled in by `org.skyscreamer:jsonassert:1.5.3` from the Spring Boot test starter.
- Testcontainers also brings its own transitive chain: `org.apache.commons:commons-compress:1.24.0` is pulled in by `org.testcontainers:testcontainers:1.21.4`.

## CVE lookup

- Looked up `org.apache.commons:commons-compress@1.24.0` and found **2 known CVEs**:
  - `CVE-2024-25710`
  - `CVE-2024-26308`
- The minimum version that resolves both is **`1.26.0`** or newer.
- This dependency is on the **test** path through Testcontainers, not the production runtime path, but it still belongs in the supply-chain inventory.
- Spot check: `com.mysql:mysql-connector-j@8.3.0` had **no known CVEs** at lookup time.

## Tested at which altitude

- **Unit** (`com.fx.api.ConversionServiceTest`): rounding, fee calculation, and the unknown-pair exception path.
- **Slice** (`com.fx.api.web.RateControllerTest`): latest-rates list, `404` for unknown pair, valid conversion `201`, invalid negative amount `400`.
- **Integration** (`com.fx.api.repo.RateRepositoryIT`): real SQL against a real MySQL started by Testcontainers.
- Verified integration assertions: `findLatest()` returns **10**, EUR/USD is **1.0818**, and an unknown pair returns empty.

## What CI guards

- CI now runs **three jobs**: `build`, `lint`, and `dependency-check`.
- `build` runs `mvn -B verify`, so unit, slice, and integration tests all run in one pipeline.
- `lint` runs `mvn -B validate` as a fast structural check.
- `dependency-check` runs `mvn -B org.owasp:dependency-check-maven:check` with `continue-on-error: true`, so the report is visible without blocking every PR.

## What CI does *not* guard

- CI does **not** do a full end-to-end browser/user flow.
- Nothing in CI starts the whole compose stack and curls it as a user would; that proof still comes from local `docker compose up`.
- CI being green does **not** by itself prove that no test was wrongly skipped; someone still has to read the summary lines.
- There is still no front-end delivery pipeline here; `fx-monitor` stays unchanged today.

## Honesty checks

- Fast-tier honesty check: `mvn test` still passed with an intentionally **invalid datasource URL** injected, which is the point — the unit and slice tests do not depend on a reachable local MySQL.
- Result observed on that run: **`Tests run: 29, Failures: 0, Errors: 0, Skipped: 1`**.
- Full-tier normal run with Docker available: `RateRepositoryIT` ran **3** tests with **`Skipped: 0`**.
- Manual repro still worth doing on GitHub/Desktop: fully quit Docker Desktop, run `./mvnw verify`, and confirm the silent-skip signature `Tests run: 3 ... Skipped: 3 ... BUILD SUCCESS`.

## Dependabot rule

- Team rule: **Dependabot PRs are reviewed within one working day; security PRs are merged the same day if CI is green.**
- Manual GitHub step still required: **Settings → Code security → enable Dependabot alerts + Dependabot security updates**.
- If org policy blocks those toggles, keep the manual CVE lookup habit and record the policy exception in the PR.

## Definition of Done

> A change is **done** only when **all** of these hold:
>
> 1. From `fx-app-spring/`, **`./mvnw verify` is green** — unit, slice **and** integration, with **nothing wrongly skipped** (read the summary line) — **and** `docker compose up` on a clean machine serves `/api/rates` returning **10** rates.
> 2. **The new behaviour has tests at the right altitude**: a new endpoint → a slice test, happy *and* failure path; a new calculation → a unit test with boundaries; new or changed SQL → an `*IT`.
> 3. **A teammate reviewed the PR** — checked out the branch, ran `./mvnw verify` themselves, and approved.
> 4. **Merged to `main` only through that PR** — never a direct push.
> 5. **`main` is still green after the merge**, and a **fresh clone** builds and verifies.
>
> Not done: a failing or wrongly-skipped test · "works on my laptop" but not on a fresh clone · code merged without review.

