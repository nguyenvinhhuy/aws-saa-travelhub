package com.travelhub.backend.cart.repository;

import org.springframework.stereotype.Repository;

import com.travelhub.backend.cart.domain.CartSession;

import io.awspring.cloud.dynamodb.DynamoDbTemplate;
import lombok.RequiredArgsConstructor;
import software.amazon.awssdk.enhanced.dynamodb.Key;

@Repository
@RequiredArgsConstructor
public class CartRepository {

    private final DynamoDbTemplate dynamoDbTemplate;

    /**
     * Loads a cart session by its session id.
     *
     * @param sessionId the cart's session id
     * @return the cart session, or null if none exists
     */
    public CartSession findBySessionId(String sessionId) {
        return dynamoDbTemplate.load(Key.builder().partitionValue(sessionId).build(), CartSession.class);
    }

    /**
     * Saves a cart session, overwriting any existing item with the same session id.
     *
     * @param cartSession the cart session to persist
     * @return the saved cart session
     */
    public CartSession save(CartSession cartSession) {
        return dynamoDbTemplate.save(cartSession);
    }

    /**
     * Deletes a cart session by its session id.
     *
     * @param sessionId the cart's session id
     */
    public void deleteBySessionId(String sessionId) {
        dynamoDbTemplate.delete(Key.builder().partitionValue(sessionId).build(), CartSession.class);
    }
}
