package com.travelhub.orderprocessor;

import java.util.function.Function;

import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import software.amazon.awssdk.services.sns.SnsClient;
import software.amazon.awssdk.services.sns.model.PublishRequest;

@SpringBootApplication
public class OrderProcessorApplication {

    public static void main(String[] args) {
        SpringApplication.run(OrderProcessorApplication.class, args);
    }

    @Bean
    public Function<SQSEvent, Void> processOrders() {
        SnsClient sns = SnsClient.create();
        ObjectMapper mapper = new ObjectMapper();
        String topicArn = System.getenv("SNS_TOPIC_ARN");

        return event -> {
            for (SQSEvent.SQSMessage message : event.getRecords()) {
                try {
                    JsonNode body = mapper.readTree(message.getBody());
                    String orderId = body.has("order_id") ? body.get("order_id").asText() : "unknown";

                    sns.publish(PublishRequest.builder()
                            .topicArn(topicArn)
                            .subject("TravelHub - Xac nhan don hang")
                            .message("Don hang " + orderId + " da duoc xu ly thanh cong.")
                            .build());
                } catch (Exception e) {
                    throw new RuntimeException("Failed to process order message: " + message.getBody(), e);
                }
            }
            return null;
        };
    }
}
