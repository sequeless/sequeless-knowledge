# Boundaries

ArchUnit rules in the `BoundaryRulesTest` of each module apply these limits.

- Core has no Spring (`knowledge-core` test, line 27).
- API and SPI types never depend on `internal`. The factory reaches it only through `DefaultAnswerQuestion` (`knowledge-core` test, lines 51 and 68).
- Autoconfiguration never reaches the `internal` package (`knowledge-spring-boot-autoconfig` test, line 50).
