package com.example.bth6workflow;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;
@RestController
@RequestMapping("/api")
public class WorkflowController {
    private final Upstream api;private final WorkflowService workflow;private final CheckoutStore db;private final boolean auth;
    public WorkflowController(Upstream api,WorkflowService workflow,CheckoutStore db,@Value("${app.auth-required}") boolean auth){
        this.api=api;this.workflow=workflow;this.db=db;this.auth=auth;
    }
    private String actor(String token){
        if(!auth)return "demo";
        if(token==null||!token.startsWith("Bearer "))throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Login required");
        try{var who=api.call("auth","GET","/auth",null,token).path("userName").asText();if(who.isBlank())throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Invalid token");return who;}
        catch(Upstream.Failure e){if(e.status==401||e.status==403)throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Invalid token");throw e;}
    }
    @PostMapping("/login") public JsonNode login(@RequestBody Map<String,Object> data){return api.call("auth","POST","/login",data);}
    @GetMapping("/health") public Map<String,Object> health(){
        var result=new LinkedHashMap<String,Object>();
        for(var x:Map.of("product","/products","order","/orders","report","/reports").entrySet()){
            try{api.call(x.getKey(),"GET",x.getValue(),null);result.put(x.getKey(),"UP");}catch(Exception e){result.put(x.getKey(),"DOWN");}
        }
        result.put("authRequired",auth);return result;
    }
    @GetMapping("/products") public JsonNode products(){return api.call("product","GET","/products",null);}
    @GetMapping("/costs") public JsonNode costs(@RequestHeader(value="Authorization",required=false)String t){actor(t);return api.call("report","GET","/costs",null);}
    @PutMapping("/costs/{id}") public JsonNode cost(@PathVariable long id,@RequestHeader(value="Authorization",required=false)String t,@RequestBody Map<String,Object>b){actor(t);return api.call("report","PUT","/costs/"+id,b);}
    @PostMapping("/checkouts") public ResponseEntity<CheckoutStore.Entry> checkout(@RequestHeader(value="Authorization",required=false)String t,
        @RequestHeader(value="Idempotency-Key",required=false)String key,@Valid @RequestBody WorkflowService.Checkout r){
        var x=workflow.checkout(key,r,actor(t));return ResponseEntity.status(switch(x.status()){case "SUCCEEDED"->201;case "ROLLED_BACK"->409;default->202;}).body(x);
    }
    @GetMapping("/checkouts") public List<CheckoutStore.Entry> checkouts(@RequestHeader(value="Authorization",required=false)String t){String a=actor(t);return db.all().stream().filter(x->x.actor().equals(a)).toList();}
    @PostMapping("/checkouts/{key}/retry-report") public CheckoutStore.Entry retry(@PathVariable String key,@RequestHeader(value="Authorization",required=false)String t){return workflow.retry(key,actor(t));}
    @GetMapping("/orders") public JsonNode orders(@RequestHeader(value="Authorization",required=false)String t){actor(t);return api.call("order","GET","/orders",null);}
    @PostMapping("/reports/generate") public JsonNode generate(@RequestHeader(value="Authorization",required=false)String t){actor(t);return api.call("report","POST","/reports/generate",null);}
    @GetMapping("/reports/{kind}") public JsonNode reports(@PathVariable String kind,@RequestHeader(value="Authorization",required=false)String t){
        actor(t);if(!Set.of("latest","products","orders").contains(kind))throw new ResponseStatusException(HttpStatus.NOT_FOUND);return api.call("report","GET","/reports/"+kind,null);
    }
    @GetMapping("/reports/{kind}/{id}") public JsonNode detail(@PathVariable String kind,@PathVariable long id,@RequestHeader(value="Authorization",required=false)String t){
        var rows=reports(kind,t);String field=switch(kind){case "products"->"productId";case "orders"->"orderId";default->throw new ResponseStatusException(HttpStatus.NOT_FOUND);};
        for(var row:rows)if(row.path(field).asLong()==id)return row;throw new ResponseStatusException(HttpStatus.NOT_FOUND,"No report row for ID");
    }
    @ExceptionHandler(ResponseStatusException.class) public ResponseEntity<Map<String,String>> requestError(ResponseStatusException e){
        return ResponseEntity.status(e.getStatusCode()).body(Map.of("error",e.getReason()==null?"Request failed":e.getReason()));
    }
    @ExceptionHandler(org.springframework.web.bind.MethodArgumentNotValidException.class) public ResponseEntity<Map<String,String>> validation(org.springframework.web.bind.MethodArgumentNotValidException e){
        String message=e.getBindingResult().getFieldErrors().stream().findFirst().map(x->x.getField()+": "+x.getDefaultMessage()).orElse("Invalid request");
        return ResponseEntity.badRequest().body(Map.of("error",message));
    }
    @ExceptionHandler(Upstream.Failure.class) public ResponseEntity<Map<String,String>> upstream(Upstream.Failure e){
        int status=e.status>=400&&e.status<500?e.status:503;return ResponseEntity.status(status).body(Map.of("error",e.getMessage()));
    }
}
