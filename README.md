# Spring Boot Tutorial

Tutorial projects for Spring Boot. The modules move from Spring Boot 1.5 on Java 8 to Spring Boot 4.2 on Java 21 one at
a time.

| Module                                           | Moved to Spring Boot 4.2 / Java 21 |
|--------------------------------------------------|------------------------------------|
| [spring-kafka](spring-kafka)                     | Yes                                |
| [spring-camunda-rest](spring-camunda-rest)       | No                                 |
| [spring-cloud](spring-cloud)                     | No                                 |
| [spring-webmvc-thymeleaf](spring-webmvc-thymeleaf) | No                               |

## Checks

`./check` builds and tests the modules that have moved, in a Java 21 container. It needs Docker.
