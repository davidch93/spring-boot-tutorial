package com.dch.tutorial.kafka;

import com.dch.tutorial.kafka.model.Greeting;
import com.dch.tutorial.kafka.service.MessageListenerService;
import com.dch.tutorial.kafka.service.MessageProducerService;
import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.apache.kafka.clients.admin.ConsumerGroupListing;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.kafka.config.KafkaListenerEndpointRegistry;
import org.springframework.kafka.listener.MessageListenerContainer;
import org.springframework.kafka.test.context.EmbeddedKafka;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Runs every listener against an embedded Kafka broker.
 */
@ExtendWith(OutputCaptureExtension.class)
@SpringBootTest(properties = "kafka.bootstrapAddress=${spring.embedded.kafka.brokers}")
@EmbeddedKafka(partitions = 5, topics = {"test", "partitioned", "filtered", "greeting"})
class SpringKafkaApplicationTests {

    @Autowired
    private MessageProducerService producer;

    @Autowired
    private MessageListenerService listener;

    @Autowired
    private KafkaListenerEndpointRegistry registry;

    @Value("${kafka.bootstrapAddress}")
    private String bootstrapAddress;

    private void waitForListeners() throws InterruptedException {
        long deadline = System.currentTimeMillis() + 30_000;
        for (MessageListenerContainer container : registry.getListenerContainers()) {
            while (container.getAssignedPartitions() == null || container.getAssignedPartitions().isEmpty()) {
                assertThat(System.currentTimeMillis()).as("partitions assigned to " + container).isLessThan(deadline);
                Thread.sleep(50);
            }
        }
    }

    private static long count(CapturedOutput output, String text) {
        return output.getAll().lines().filter(line -> line.contains(text)).count();
    }

    @Test
    void defaultTopicGoesToFooBarAndHeadersListeners(CapturedOutput output) throws Exception {
        waitForListeners();
        producer.sendMessage("Hello, World!");

        assertThat(listener.latch.await(10, TimeUnit.SECONDS)).isTrue();
        Thread.sleep(500);
        assertThat(count(output, "Received Message in group 'foo': Hello, World!")).isEqualTo(1);
        assertThat(count(output, "Received Message in group 'bar': Hello, World!")).isEqualTo(1);
        assertThat(count(output, "Received Message: Hello, World! from partition: ")).isEqualTo(1);
    }

    @Test
    void partitionedTopicGoesOnlyToPartitionsZeroAndThree(CapturedOutput output) throws Exception {
        waitForListeners();
        for (int i = 0; i < 5; i++) {
            producer.sendMessageToPartition("Hello To Partitioned Topic!", i);
        }

        assertThat(listener.partitionLatch.await(10, TimeUnit.SECONDS)).isTrue();
        Thread.sleep(500);
        assertThat(count(output, "Received Message: Hello To Partitioned Topic! from partition: 0")).isEqualTo(1);
        assertThat(count(output, "Received Message: Hello To Partitioned Topic! from partition: 3")).isEqualTo(1);
        assertThat(count(output, "Hello To Partitioned Topic!")).isEqualTo(2);
    }

    @Test
    void filteredTopicDropsMessagesContainingWorld(CapturedOutput output) throws Exception {
        waitForListeners();
        producer.sendMessageToFiltered("Hello Everyone!");
        producer.sendMessageToFiltered("Hello World!");

        assertThat(listener.filterLatch.await(10, TimeUnit.SECONDS)).isTrue();
        Thread.sleep(500);
        assertThat(count(output, "Received Message in filtered listener: Hello Everyone!")).isEqualTo(1);
        assertThat(count(output, "Received Message in filtered listener: Hello World!")).isZero();
    }

    @Test
    void greetingIsDeserializedIntoObject(CapturedOutput output) throws Exception {
        waitForListeners();
        producer.sendGreetingMessage(new Greeting("Greetings", "World!"));

        assertThat(listener.greetingLatch.await(10, TimeUnit.SECONDS)).isTrue();
        Thread.sleep(500);
        assertThat(count(output, "Received greeting message: Greetings, World!!")).isEqualTo(1);
    }

    @Test
    void listenersRunInTheGroupsTheyAreNamedAfter() throws Exception {
        waitForListeners();
        producer.sendMessage("Hello, groups!");
        assertThat(listener.latch.await(10, TimeUnit.SECONDS)).isTrue();
        Thread.sleep(500);

        try (AdminClient admin = AdminClient.create(Map.<String, Object>of(
                AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapAddress))) {
            Set<String> groups = admin.listConsumerGroups().all().get(10, TimeUnit.SECONDS).stream()
                    .map(ConsumerGroupListing::groupId)
                    .collect(Collectors.toSet());
            assertThat(groups).contains("foo", "bar", "headers").doesNotContain("kafka");
        }
    }
}
