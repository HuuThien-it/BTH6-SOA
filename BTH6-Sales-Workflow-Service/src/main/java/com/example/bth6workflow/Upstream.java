package com.example.bth6workflow;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.Map;
@Component
public class Upstream {
    private final Map<String,String> urls;
    private final ObjectMapper json;
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4)).build();
    public Upstream(ObjectMapper json, @Value("${app.product-url}") String p, @Value("${app.order-url}") String o,
                    @Value("${app.report-url}") String r, @Value("${app.auth-url}") String a) {
        this.json=json; urls=Map.of("product",p,"order",o,"report",r,"auth",a);
    }
    public JsonNode call(String service,String method,String path,Object body) { return call(service,method,path,body,null); }
    public JsonNode call(String service,String method,String path,Object body,String token) {
        try {
            var builder=HttpRequest.newBuilder(URI.create(urls.get(service)+path)).timeout(Duration.ofSeconds(10))
                .header("Accept","application/json").header("Content-Type","application/json");
            if(token!=null) builder.header("Authorization",token);
            var request=builder.method(method,body==null?HttpRequest.BodyPublishers.noBody():HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body))).build();
            var res=client.send(request,HttpResponse.BodyHandlers.ofString());
            if(res.statusCode()<200 || res.statusCode()>=300)
                throw new Failure(res.statusCode(),service+" "+method+" "+path+" returned HTTP "+res.statusCode(),false);
            return res.body().isBlank()?json.nullNode():json.readTree(res.body());
        } catch(Failure e){throw e;}
        catch(InterruptedException e){Thread.currentThread().interrupt();throw new Failure(503,service+" interrupted",true);}
        catch(Exception e){throw new Failure(503,service+" unavailable or invalid response",true);}
    }
    public static class Failure extends RuntimeException {
        public final int status; public final boolean uncertain;
        public Failure(int status,String msg,boolean uncertain){super(msg);this.status=status;this.uncertain=uncertain;}
    }
}
