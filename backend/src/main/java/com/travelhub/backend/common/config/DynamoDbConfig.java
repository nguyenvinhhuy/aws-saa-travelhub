package com.travelhub.backend.common.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.awspring.cloud.dynamodb.DynamoDbTableNameResolver;
import lombok.RequiredArgsConstructor;

// Single-table project: every entity resolves to the one table already provisioned by Terraform.
@Configuration
@RequiredArgsConstructor
public class DynamoDbConfig {

    private final DynamoDbProperties dynamoDbProperties;

    /**
     * Builds the table name resolver used by {@code DynamoDbTemplate}.
     *
     * @return a resolver that always returns the configured table name
     */
    @Bean
    public DynamoDbTableNameResolver dynamoDbTableNameResolver() {
        return new DynamoDbTableNameResolver() {
            @Override
            public <T> String resolve(Class<T> clazz) {
                return dynamoDbProperties.tableName();
            }
        };
    }
}
