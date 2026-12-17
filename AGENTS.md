# AGENTS.md

Spring Boot tutorials, one Maven module each. Everything used to be on Spring Boot 1.5 and Java 8; the modules move to
Spring Boot 4.2 and Java 21 one at a time.

## How the move works

- A module that has moved takes `spring-boot-starter-parent` 4.2 as its own parent and no longer inherits from the root
  `pom.xml`.
- The root `pom.xml` lists only the modules that have not moved yet. It goes away with the last one.
- `./check` builds and tests the modules that have moved, and only those. When you move a module, add it to the
  `for module in ...` list in `./check`.
- The README table of modules says which ones have moved.

## Checks

```sh
./check
```
