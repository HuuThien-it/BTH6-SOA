package com.example.bth4order.dto;
import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
public record OrderItemRequest(
        @JsonAlias("product_id") @NotNull @Positive Long productId,
        @NotNull @Positive Integer quantity,
        @JsonAlias("unit_price") @DecimalMin("0") BigDecimal unitPrice
) {
    public OrderItemRequest(Long productId,Integer quantity){this(productId,quantity,null);}
}
