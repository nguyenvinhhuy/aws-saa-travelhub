package com.travelhub.backend.cart.domain;

import java.math.BigDecimal;

import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbBean;

// Plain getters/setters, not Lombok: DynamoDB's BeanTableSchema requires annotations on the getter itself.
@DynamoDbBean
public class CartItem {

    private Long tourId;
    private Integer quantity;
    private BigDecimal unitPrice;

    public Long getTourId() {
        return tourId;
    }

    public void setTourId(Long tourId) {
        this.tourId = tourId;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(BigDecimal unitPrice) {
        this.unitPrice = unitPrice;
    }
}
