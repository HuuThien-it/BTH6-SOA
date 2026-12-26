package com.example.bth6workflow;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.util.*;
@Repository
public class CheckoutStore {
    private final JdbcTemplate jdbc;
    public CheckoutStore(JdbcTemplate jdbc){this.jdbc=jdbc;}
    public record Entry(String key,String customerName,String customerEmail,String actor,String itemsJson,
                        String status,Long orderId,Long reportId,String error) {}
    private Entry read(java.sql.ResultSet r,int n) throws java.sql.SQLException {
        return new Entry(r.getString("idempotency_key"),r.getString("customer_name"),r.getString("customer_email"),
                r.getString("actor"),r.getString("items_json"),r.getString("status"),
                r.getObject("order_id",Long.class),r.getObject("report_id",Long.class),r.getString("error_message"));
    }
    public Optional<Entry> find(String key){return jdbc.query("SELECT * FROM checkouts WHERE idempotency_key=?",this::read,key).stream().findFirst();}
    public List<Entry> all(){return jdbc.query("SELECT * FROM checkouts ORDER BY updated_at DESC LIMIT 100",this::read);}
    public void insert(String key,String name,String email,String actor,String items){
        jdbc.update("INSERT INTO checkouts(idempotency_key,customer_name,customer_email,actor,items_json,status) VALUES(?,?,?,?,?,?)",key,name,email,actor,items,"STARTED");
    }
    public Entry update(String key,String status,Long orderId,Long reportId,String error){
        if(error!=null&&error.length()>1900)error=error.substring(0,1900);
        jdbc.update("UPDATE checkouts SET status=?,order_id=?,report_id=?,error_message=?,updated_at=CURRENT_TIMESTAMP WHERE idempotency_key=?",status,orderId,reportId,error,key);
        return find(key).orElseThrow();
    }
}
