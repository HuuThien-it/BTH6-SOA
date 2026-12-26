package com.example.bth4order.controller;

import com.example.bth4order.dto.OrderRequest;
import com.example.bth4order.dto.OrderResponse;
import com.example.bth4order.dto.UpdateStatusRequest;
import com.example.bth4order.service.OrderService;
import jakarta.validation.Valid;
import jakarta.validation.Validator;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.example.bth4order.entity.OrderStatus;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.Locale;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.util.List;

@RestController
@RequestMapping({"/orders", "/api/orders"})
public class OrderController {
    private final OrderService service;

    private final ObjectMapper mapper; private final Validator validator;
    public OrderController(OrderService service,ObjectMapper mapper,Validator validator) {
        this.service=service;this.mapper=mapper;this.validator=validator;
    }

    @GetMapping
    public List<OrderResponse> findAll() { return service.findAll(); }

    @GetMapping("/{id}")
    public OrderResponse findById(@PathVariable Long id) { return service.findById(id); }

    @PostMapping
    public ResponseEntity<OrderResponse> create(@Valid @RequestBody OrderRequest request) {
        OrderResponse result = service.create(request);
        return ResponseEntity.created(URI.create("/orders/" + result.id())).body(result);
    }

    @PutMapping("/{id}")
    public OrderResponse update(@PathVariable Long id, @RequestBody JsonNode request) {
        if(request.has("status")){
            try{
                var status=OrderStatus.valueOf(request.get("status").asText().toUpperCase(Locale.ROOT));
                return service.updateStatus(id,new UpdateStatusRequest(status));
            }catch(IllegalArgumentException e){throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid status");}
        }
        try{
            var body=mapper.treeToValue(request,OrderRequest.class);
            if(body==null||!validator.validate(body).isEmpty())throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid order data");
            return service.update(id,body);
        }catch(com.fasterxml.jackson.core.JsonProcessingException e){throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid order data");}
    }

    @PatchMapping("/{id}/status")
    public OrderResponse updateStatus(@PathVariable Long id, @Valid @RequestBody UpdateStatusRequest request) {
        return service.updateStatus(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
