package com.example.bth6workflow;
import com.fasterxml.jackson.databind.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@SpringBootTest
class WorkflowIntegrationTest {
 @Autowired WorkflowService service;
 @Autowired JdbcTemplate jdbc;
 @Autowired ObjectMapper json;
 @MockitoBean Upstream api;
 AtomicInteger stock;
 JsonNode node(String text){try{return json.readTree(text);}catch(Exception e){throw new RuntimeException(e);}}
 @BeforeEach void setup(){
   jdbc.update("DELETE FROM checkouts");stock=new AtomicInteger(10);
   when(api.call("report","GET","/costs",null)).thenReturn(node("[{\"productId\":1,\"unitCost\":14000000}]"));
   when(api.call("product","GET","/products/1",null)).thenAnswer(i->node("{\"id\":1,\"name\":\"Laptop\",\"price\":18500000,\"quantity\":"+stock.get()+"}"));
   when(api.call(eq("product"),eq("PUT"),eq("/products/1"),any())).thenAnswer(i->{stock.set(((JsonNode)i.getArgument(3)).path("quantity").asInt());return node("{}");});
   when(api.call(eq("order"),eq("POST"),eq("/orders"),any())).thenReturn(node("{\"id\":7}"));
   when(api.call(eq("order"),eq("POST"),eq("/order_items"),any())).thenReturn(node("{\"id\":7}"));
   when(api.call(eq("order"),eq("PUT"),eq("/orders/7"),any())).thenReturn(node("{}"));
   when(api.call("order","GET","/orders/7",null)).thenReturn(node("{\"status\":\"PENDING\"}"));
   when(api.call("report","POST","/reports/generate",null)).thenReturn(node("{\"summary\":{\"id\":12}}"));
 }
 WorkflowService.Checkout order(int qty){return new WorkflowService.Checkout("Test","test@example.com",List.of(new WorkflowService.Item(1,qty)));}
 @Test void successfulCheckoutAndIdempotence(){
  var a=service.checkout("test",order(2),"student");
  assertEquals("SUCCEEDED",a.status());assertEquals(7L,a.orderId());assertEquals(12L,a.reportId());assertEquals(8,stock.get());
  assertEquals(a,service.checkout("test",order(2),"student"));assertEquals(8,stock.get());
  verify(api,times(1)).call(eq("order"),eq("POST"),eq("/orders"),any());
 }
 @Test void insufficientStock(){assertThrows(ResponseStatusException.class,()->service.checkout("stock",order(11),"student"));assertEquals(10,stock.get());verify(api,never()).call(eq("order"),eq("POST"),eq("/orders"),any());}
 @Test void missingCost(){when(api.call("report","GET","/costs",null)).thenReturn(node("[]"));assertThrows(ResponseStatusException.class,()->service.checkout("cost",order(1),"student"));}
 @Test void reportRetryNoDoubleStock(){
  when(api.call("report","POST","/reports/generate",null)).thenThrow(new Upstream.Failure(422,"No cost",false)).thenReturn(node("{\"summary\":{\"id\":12}}"));
  assertEquals("REPORT_PENDING",service.checkout("retry",order(2),"student").status());assertEquals(8,stock.get());
  assertEquals("SUCCEEDED",service.retry("retry","student").status());assertEquals(8,stock.get());
 }
 @Test void knownFailureCompensates(){
  when(api.call("order","PUT","/orders/7",Map.of("status","CONFIRMED"))).thenThrow(new Upstream.Failure(409,"Conflict",false));
  var r=service.checkout("rollback",order(2),"student");assertEquals("ROLLED_BACK",r.status());assertEquals(10,stock.get());
  verify(api).call("order","PUT","/orders/7",Map.of("status","CANCELLED"));
 }
 @Test void uncertainWriteRequiresReconciliation(){
  when(api.call(eq("product"),eq("PUT"),eq("/products/1"),any())).thenThrow(new Upstream.Failure(503,"Unknown outcome",true));
  assertEquals("NEEDS_RECONCILIATION",service.checkout("unknown",order(2),"student").status());
 }
 @Test void keyConflict(){
  service.checkout("same",order(1),"student");assertThrows(ResponseStatusException.class,()->service.checkout("same",order(2),"student"));
 }
 @Test void duplicatedItemsMerged(){
  assertEquals(List.of(new WorkflowService.Item(1,5)),WorkflowService.merge(List.of(new WorkflowService.Item(1,2),new WorkflowService.Item(1,3))));
 }
}
