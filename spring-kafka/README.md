# Spring Kafka

Spring Boot 4.2 on Java 21 with Spring for Apache Kafka: a producer and listeners that use `@KafkaListener` with
different container factories.

| Topic         | Listener                                                                 |
|---------------|--------------------------------------------------------------------------|
| `test`        | Groups `foo` and `bar`, and a listener that also reads the partition     |
| `partitioned` | Partitions 0 and 3 only (the topic has 5 partitions)                     |
| `filtered`    | Drops every message that contains `World`                                |
| `greeting`    | Reads JSON into a `Greeting` object                                      |

`SpringKafkaApplication` sends to each topic, waits until every expected message has arrived (at most 10 seconds per
topic) and then ends.

## Run

Start a broker on `localhost:7092` (`kafka.bootstrapAddress` in `application.yml`), create the `partitioned` topic with
5 partitions, then:

```sh
mvn -f spring-kafka/pom.xml spring-boot:run
```

## Test

The tests run against an embedded Kafka broker (`spring-kafka-test`). From the repository root:

```sh
./check
```
