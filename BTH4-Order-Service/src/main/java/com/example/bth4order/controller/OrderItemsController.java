package com.example.bth4order.controller;
import com.example.bth4order.dto.*;
import com.example.bth4order.service.OrderService;
import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import java.util.List;
@RestController
@RequestMapping({"/order_items","/api/order_items"})
public class OrderItemsController {
    private final OrderService service;
    public OrderItemsController(OrderService service){this.service=service;}
    public record AddItems(@JsonAlias("order_id") @NotNull @Positive Long orderId,@NotEmpty List<@NotNull @Valid OrderItemRequest> items){}
    @PostMapping public ResponseEntity<OrderResponse> add(@Valid @RequestBody AddItems request){
        return ResponseEntity.status(201).body(service.addItems(request.orderId(),request.items()));
    }
}
