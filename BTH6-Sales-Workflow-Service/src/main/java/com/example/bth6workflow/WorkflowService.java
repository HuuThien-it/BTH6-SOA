package com.example.bth6workflow;
import com.fasterxml.jackson.databind.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.util.*;
@Service
public class WorkflowService {
    public record Item(@Positive long productId,@Positive int quantity) {}
    public record Checkout(@NotBlank @Size(max=150) String customerName,
                           @NotBlank @Email @Size(max=254) String customerEmail,
                           @NotEmpty @Size(max=50) List<@NotNull @Valid Item> items){}
    private final Upstream api; private final CheckoutStore db; private final ObjectMapper mapper;
    public WorkflowService(Upstream api,CheckoutStore db,ObjectMapper mapper){this.api=api;this.db=db;this.mapper=mapper;}
    private static ResponseStatusException bad(HttpStatus s,String msg){return new ResponseStatusException(s,msg);}
    public static List<Item> merge(List<Item> items){
        var merged=new TreeMap<Long,Integer>();
        try{for(var i:items){if(i==null||i.productId<=0||i.quantity<=0)throw bad(HttpStatus.BAD_REQUEST,"Invalid item");merged.merge(i.productId,i.quantity,Math::addExact);}}
        catch(ArithmeticException e){throw bad(HttpStatus.BAD_REQUEST,"Quantity overflow");}
        return merged.entrySet().stream().map(e->new Item(e.getKey(),e.getValue())).toList();
    }
    private String json(Object obj){try{return mapper.writeValueAsString(obj);}catch(Exception e){throw new IllegalStateException(e);}}
    private JsonNode product(long id){return api.call("product","GET","/products/"+id,null);}
    private int stock(JsonNode p){if(!p.path("quantity").isIntegralNumber())throw new IllegalStateException("Invalid stock response");return p.path("quantity").asInt();}
    private void putStock(JsonNode p,int quantity){
        var body=mapper.createObjectNode();
        body.set("name",p.get("name"));body.set("description",p.get("description"));body.set("price",p.get("price"));body.put("quantity",quantity);
        api.call("product","PUT","/products/"+p.path("id").asLong(),body);
    }
    private void status(long orderId,String status){api.call("order","PUT","/orders/"+orderId,Map.of("status",status));}
    private long requiredId(JsonNode n){if(!n.isIntegralNumber()||n.asLong()<=0)throw new IllegalStateException("Missing upstream ID");return n.asLong();}
    public synchronized CheckoutStore.Entry checkout(String key,Checkout request,String actor){
        if(key==null||!key.matches("[A-Za-z0-9_.-]{1,128}"))throw bad(HttpStatus.BAD_REQUEST,"Valid Idempotency-Key required");
        var items=merge(request.items);String payload=json(items);String name=request.customerName.trim(),email=request.customerEmail.trim();
        var old=db.find(key);
        if(old.isPresent()){
            var x=old.get();
            if(!x.itemsJson().equals(payload)||!x.customerName().equals(name)||!x.customerEmail().equals(email)||!x.actor().equals(actor))
                throw bad(HttpStatus.CONFLICT,"Idempotency-Key already used for different data");
            return x;
        }
        // Preflight before writing anything. TH5 must have a cost for all completed sales, including past orders.
        var costs=api.call("report","GET","/costs",null);
        var lines=new ArrayList<Map<String,Object>>();
        for(var item:items){
            var p=product(item.productId);
            if(stock(p)<item.quantity)throw bad(HttpStatus.UNPROCESSABLE_ENTITY,"Insufficient stock for "+item.productId);
            boolean found=false;for(var c:costs)if(c.path("productId").asLong()==item.productId&&c.path("unitCost").isNumber())found=true;
            if(!found)throw bad(HttpStatus.UNPROCESSABLE_ENTITY,"Missing unit cost for "+item.productId+"; set PUT /costs/{id} first");
            if(!p.path("price").isNumber()||p.path("price").decimalValue().signum()<0)throw bad(HttpStatus.BAD_GATEWAY,"Invalid product price");
            lines.add(Map.of("product_id",item.productId,"quantity",item.quantity,"unit_price",p.path("price").decimalValue()));
        }
        db.insert(key,name,email,actor,payload);
        Long oid=null;boolean completed=false,uncertain=false;var changed=new ArrayList<Item>();
        try{
            // BTH4 draft and order_items follow the exercise endpoints; TH4 verifies the price.
            oid=requiredId(api.call("order","POST","/orders",Map.of("customer_name",name,"customer_email",email)).path("id"));
            db.update(key,"ORDER_CREATED",oid,null,null);
            api.call("order","POST","/order_items",Map.of("order_id",oid,"items",lines));
            db.update(key,"ITEMS_ADDED",oid,null,null);
            for(var item:items){
                var p=product(item.productId);int available=stock(p);
                if(available<item.quantity)throw bad(HttpStatus.UNPROCESSABLE_ENTITY,"Insufficient stock");
                putStock(p,available-item.quantity);changed.add(item);
                db.update(key,"STOCK_UPDATED",oid,null,null);
            }
            status(oid,"CONFIRMED");db.update(key,"CONFIRMED",oid,null,null);
            status(oid,"COMPLETED");completed=true;db.update(key,"COMPLETED",oid,null,null);
        }catch(Exception e){
            uncertain=e instanceof Upstream.Failure f && (f.uncertain||f.status>=500);
            // If completion response was lost, check the order; if still uncertain do not mutate stock.
            if(oid!=null){
                try{completed="COMPLETED".equals(api.call("order","GET","/orders/"+oid,null).path("status").asText());}
                catch(Exception ignored){uncertain=true;}
            }
            if(completed)return db.update(key,"REPORT_PENDING",oid,null,e.getMessage());
            if(uncertain||oid==null&&!(e instanceof Upstream.Failure f && f.status>=400&&f.status<500))
                return db.update(key,"NEEDS_RECONCILIATION",oid,null,e.getMessage());
            // Cancel before undoing stock, to avoid restoring stock when an order may actually be completed.
            try{
                if(oid!=null)status(oid,"CANCELLED");
                Collections.reverse(changed);
                for(var item:changed){var p=product(item.productId);putStock(p,Math.addExact(stock(p),item.quantity));}
                return db.update(key,"ROLLED_BACK",oid,null,e.getMessage());
            }catch(Exception rollback){return db.update(key,"NEEDS_RECONCILIATION",oid,null,e.getMessage()+"; rollback: "+rollback.getMessage());}
        }
        return report(key,oid);
    }
    private CheckoutStore.Entry report(String key,Long oid){
        try{
            long rid=requiredId(api.call("report","POST","/reports/generate",null).path("summary").path("id"));
            return db.update(key,"SUCCEEDED",oid,rid,null);
        }catch(Exception e){return db.update(key,"REPORT_PENDING",oid,null,e.getMessage());}
    }
    public synchronized CheckoutStore.Entry retry(String key,String actor){
        var entry=db.find(key).orElseThrow(()->bad(HttpStatus.NOT_FOUND,"Checkout not found"));
        if(!entry.actor().equals(actor))throw bad(HttpStatus.FORBIDDEN,"Checkout belongs to another user");
        if(entry.status().equals("SUCCEEDED"))return entry;
        if(!entry.status().equals("REPORT_PENDING"))throw bad(HttpStatus.CONFLICT,"Only REPORT_PENDING can retry");
        return report(key,entry.orderId());
    }
}
