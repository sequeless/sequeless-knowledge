# Contributing to sequeless-knowledge

## Setup

Requires JDK 25. The Maven wrapper (`./mvnw`) is committed, so no local Maven install is needed.
The devcontainer (`.devcontainer/`) provides a ready JDK 25 toolchain.

Library modules build with `--release 21` through the `sequeless-build` parent. The build JDK is always 25. You must have a read token because Maven reads the `github` package registry:

```bash
export GITHUB_PACKAGES_TOKEN=<PAT with read:packages>   # local builds only
make verify    # confirm a green baseline
```

CI reads the organization secret `PACKAGES_READ_TOKEN`.

Your `~/.m2/settings.xml` needs a `github` server entry (`server-id: github`). Its password is `${env.GITHUB_PACKAGES_TOKEN}`, so the entry reads the variable you export above.

CI calls reusable workflows from `sequeless-build`. A commit SHA pins each call. CI and release use tag `workflows-v0.1.3`. CodeQL uses tag `workflows-v0.1.2`. The parent POM is `sequeless-build-parent` 0.1.3.

There are no local git hooks. Conventional Commits are checked in CI, not on commit.

## Workflow

1. **Branch** off `main`.
2. **Make the change** with tests. The test is the specification. Format with `make fmt`.
3. **Verify** with `make verify`.
4. **Commit** using Conventional Commits.
5. **Open a PR** following the template. The `pr-title.yml` check lints the PR title with commitlint.
6. **Merge by squash.** The PR title becomes the commit on `main`. release-please reads it.

## Conventional Commits

`feat`, `fix`, `docs`, `style`, `refactor`, `perf`, `test`, `build`, `ci`, `chore`, `revert`.
Use `feat!:` or a `BREAKING CHANGE:` footer for majors. release-please derives versions and
changelogs from these titles. Never hand-edit a `CHANGELOG.md`.

## Recording a decision (ADR)

`make new-adr title="Short title"` scaffolds the next-numbered record under `docs/adr/`. Fill in
Context, Decision and Consequences. ADRs are immutable: supersede with a new one instead of editing.

## Quality gates

Spotless (format), Enforcer (dependency hygiene, including the parent's Spring, Jena and Lombok
ban on core modules), and ArchUnit (boundaries) all run in `make verify`. CodeQL and Sonar run in CI.

## Coverage (JaCoCo)

The JaCoCo plugin from the parent POM writes coverage reports to `<module>/target/site/jacoco/`.

No coverage threshold applies. The build does not fail on low coverage.

Sonar reads the three JaCoCo XML reports that `sonar-project.properties` lists.
