package com.example.bth4order.dto;
import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;

public record OrderRequest(
        @JsonAlias("customer_name") @NotBlank @Size(max=150) String customerName,
        @JsonAlias("customer_email") @Email @Size(max=254) String customerEmail,
        List<@NotNull @Valid OrderItemRequest> items
) {
    public OrderRequest(String name,List<OrderItemRequest> items){this(name,null,items);}
}
