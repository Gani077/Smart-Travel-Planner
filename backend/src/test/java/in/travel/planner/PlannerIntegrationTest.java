package in.travel.planner;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.*;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.test.context.ActiveProfiles;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.http.HttpMethod.*;

@EnabledIfEnvironmentVariable(named="TEST_DB_URL",matches="jdbc:mysql://[^/]+/travel_test")
@ActiveProfiles("test")
@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties={"spring.datasource.url=${TEST_DB_URL}","server.port=0"})
class PlannerIntegrationTest {
    @Autowired TestRestTemplate http;
    @Autowired JwtEncoder encoder;
    private String token, trip;
    private long g;
    private final String day = "2027-01-10";

    private ResponseEntity<JsonNode> request(HttpMethod method, String url, Object body) {
        var headers = new HttpHeaders();
        if (token!=null) headers.setBearerAuth(token);
        return http.exchange("/api"+url,method,new HttpEntity<>(body,headers),JsonNode.class);
    }

    private JsonNode call(HttpMethod method, String url, Object body, int status) {
        var response = request(method,url,body);
        assertEquals(status,response.getStatusCode().value(),method+" "+url);
        return response.getBody();
    }

    private String account() {
        var email = UUID.randomUUID()+"@example.org";
        var password = UUID.randomUUID().toString();
        call(POST,"/auth/register",Map.of("email",email,"password",password,"name","Ganesh"),201);
        return call(POST,"/auth/login",Map.of("email",email,"password",password),200).get("token").asText();
    }

    private Map<String,String> form(String start, String end, String budget) {
        return Map.of("title","Goa","origin","Pune","destination","Goa","startDate",start,"endDate",end,"budget",budget);
    }

    @BeforeEach void setup() {
        token = account();
        trip = "/trips/"+call(POST,"/trips",form(day,"2027-01-12","10000"),201).get("id").asLong();
        g = get("/members").get(0).get("id").asLong();
    }

    private JsonNode get(String path) { return call(GET,trip+path,null,200); }

    private long join(String name) {
        return call(POST,trip+"/members",Map.of("name",name),201).get("id").asLong();
    }

    private Map<String,Object> bill(String value, long payer, List<Long> ids) {
        return new HashMap<>(Map.of("title","Lunch","amount",value,"category","Food",
            "payerId",payer,"participantIds",ids,"date",day));
    }

    private long add(String value, long payer, List<Long> ids) {
        return call(POST,trip+"/expenses",bill(value,payer,ids),201).get("id").asLong();
    }

    private Map<String,Object> payment(long from, long to, String amount) {
        return Map.of("senderId",from,"receiverId",to,"amount",amount,"confirmationId",UUID.randomUUID());
    }

    @Test void goaExampleAndRetry() {
        long a=join("Friend A"), b=join("Friend B"), c=join("Friend C");
        var group = List.of(g,a,b,c);
        add("4000",g,group);
        add("2000",a,group);
        add("1500",b,group);
        add("500",c,group);
        var budget = get("/budgets");
        assertEquals(8000,budget.get("spent").asInt());
        assertEquals(2000,budget.get("remaining").asInt());
        assertEquals(80,budget.get("usage").asInt());
        var balances = get("/balances");
        for (var member : balances.get("members")) assertEquals(2000,member.get("share").asInt());
        assertEquals(2000,balances.at("/members/0/net").asInt());
        assertEquals(0,balances.at("/members/1/net").asInt());
        assertEquals(-500,balances.at("/members/2/net").asInt());
        assertEquals(-1500,balances.at("/members/3/net").asInt());
        assertEquals(2,balances.get("suggestions").size());
        assertEquals(b,balances.at("/suggestions/0/senderId").asLong());
        var first = payment(b,g,"500");
        var receipt = call(POST,trip+"/settlements",first,200);
        assertEquals(receipt,call(POST,trip+"/settlements",first,200));
        assertEquals(1,get("/settlements").size());
        var remaining = get("/balances").get("suggestions");
        assertEquals(1,remaining.size());
        assertEquals(c,remaining.get(0).get("senderId").asLong());
        call(POST,trip+"/settlements",payment(b,g,"500"),409);
        call(POST,trip+"/settlements",payment(c,g,"1501"),409);
        call(POST,trip+"/settlements",payment(c,g,"1500"),200);
        for (var m : get("/balances").get("members")) assertEquals(0,m.get("net").asDouble());
        assertEquals(8000,get("/budgets").get("spent").asInt());
        call(DELETE,trip,null,204);
        call(GET,trip,null,404);
    }

    @Test void subsetLateJoinEditAndDeletePreserveRepayments() {
        long a=join("A"), b=join("B");
        var ids = List.of(b,a);
        long id = add("600",g,ids);
        join("C");
        assertEquals(2,get("/expenses").at("/0/shares").size());
        assertEquals(300,get("/expenses").at("/0/shares/"+a).asInt());
        call(POST,trip+"/settlements",payment(a,g,"300"),200);
        call(PUT,trip+"/expenses/"+id,bill("450",g,ids),200);
        var shares = get("/expenses?category=Food").at("/0/shares");
        assertEquals(2,shares.size());
        assertEquals(225,shares.get(""+a).asInt());
        assertTrue(get("/expenses?category=Stay").isEmpty());
        assertEquals(450,get("/budgets").get("spent").asInt());
        assertEquals(75,get("/balances").at("/members/1/net").asInt());
        call(DELETE,trip+"/members/"+b,null,409);
        call(DELETE,trip+"/expenses/"+id,null,204);
        assertEquals(0,get("/budgets").get("spent").asInt());
        assertEquals(1,get("/settlements").size());
        assertEquals(-300,get("/balances").at("/members/0/net").asInt());
        call(DELETE,trip+"/members/"+a,null,409);
        call(DELETE,trip+"/members/"+b,null,204);
    }

    @Test void sameDaySoloAndOverspend() {
        call(PUT,trip,form(day,day,"10"),200);
        add("10.01",g,List.of(g));
        assertTrue(get("/budgets").get("overBudget").asBoolean());
        assertEquals(-0.01,get("/budgets").get("remaining").asDouble());
        assertTrue(get("/balances").get("suggestions").isEmpty());
        call(PUT,trip,form("2027-01-11","2027-01-12","10"),400);
        call(DELETE,trip+"/members/"+g,null,409);
    }

    @Test void datesAllocationsAndEstimates() {
        var activity = new HashMap<>(Map.of("title","Swim","place","Beach","time","09:00","date",day,"estimate","500"));
        var id = call(POST,trip+"/itinerary",activity,201).get("id").asLong();
        assertEquals(0,get("/budgets").get("spent").asInt());
        call(PUT,trip,form("2027-01-11","2027-01-12","10000"),400);
        activity.put("date","2027-01-13");
        call(PUT,trip+"/itinerary/"+id,activity,400);
        assertEquals(day,get("/itinerary").get(0).get("date").asText());
        var plan = new HashMap<>(Map.of("Transport",0,"Food",0,"Stay",5000,"Activities",0,"Other",0));
        for (int n : new int[]{-1,5001}) {
            plan.put("Food",n);
            call(PUT,trip+"/budgets",Map.of("allocations",plan),400);
        }
        plan.put("Food",2000);
        assertEquals(3000,call(PUT,trip+"/budgets",Map.of("allocations",plan),200).get("unallocated").asInt());
        call(PUT,trip,form(day,"2027-01-12","6999"),400);
    }

    @Test void invalidRequestsLeaveNoExpenses() {
        call(POST,"/trips",form(day,"2027-01-09","1"),400);
        call(POST,"/trips",form(day,day,"0"),400);
        call(POST,trip+"/members",Map.of("name","  "),400);
        var url = trip+"/expenses";
        for (String bad : List.of("0","-1","99.001")) {
            var error = call(POST,url,bill(bad,g,List.of(g)),400);
            assertTrue(error.get("fields").has("amount"));
        }
        call(POST,url,bill("50",g,List.of()),400);
        call(POST,url,bill("50",g,List.of(g,g)),400);
        var invalid = bill("10",g,List.of(g));
        invalid.put("date","2027-01-09");
        call(POST,url,invalid,400);
        call(DELETE,url+"/99999999",null,404);
        assertTrue(get("/expenses").isEmpty());
    }

    @Test void isolatesTripsAccountsAndExpiredSessions() {
        var other = "/trips/"+call(POST,"/trips",form(day,day,"10"),201).get("id").asLong();
        long m = call(GET,other+"/members",null,200).get(0).get("id").asLong();
        call(POST,trip+"/expenses",bill("10",m,List.of(g)),404);
        call(POST,trip+"/expenses",bill("10",g,List.of(m)),404);
        call(POST,trip+"/settlements",payment(g,m,"1"),404);
        call(DELETE,trip+"/members/"+m,null,404);
        long expense = add("10",g,List.of(g));
        call(DELETE,other+"/expenses/"+expense,null,404);
        token = null;
        call(GET,trip,null,401);
        token = account();
        for (var suffix : List.of("","/snapshot","/members","/expenses","/itinerary","/balances","/budgets","/settlements"))
            call(GET,trip+suffix,null,404);
        call(DELETE,trip,null,404);
        call(POST,trip+"/members",Map.of("name","A"),404);
        var claims = JwtClaimsSet.builder().subject("1").issuer("travel-planner")
            .issuedAt(Instant.now().minusSeconds(100)).expiresAt(Instant.now().minusSeconds(3)).build();
        token = encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(),claims)).getTokenValue();
        call(GET,"/trips",null,401);
    }

    @Test void competingPaymentsOnlyRecordOnce() {
        long a = join("A");
        add("100",g,List.of(a));
        var url = trip+"/settlements";
        var first = CompletableFuture.supplyAsync(()->request(POST,url,payment(a,g,"100")));
        var second = request(POST,url,payment(a,g,"100"));
        assertEquals(Set.of(200,409),Set.of(first.join().getStatusCode().value(),second.getStatusCode().value()));
        assertEquals(1,get("/settlements").size());
    }

    @Test void duplicateBillDoesNotChangeTotal() {
        var body = bill("100",g,List.of(g));
        body.put("submissionId",UUID.randomUUID());
        call(POST,trip+"/expenses",body,201);
        call(POST,trip+"/expenses",body,409);
        assertEquals(100,get("/snapshot").at("/budget/spent").asInt());
        assertEquals(1,get("/expenses").size());
    }

    @Test void guestIsIsolatedAndBadPasswordFails() {
        var email = UUID.randomUUID()+"@example.org";
        call(POST,"/auth/register",Map.of("email",email,"name","Test","password",UUID.randomUUID()),201);
        call(POST,"/auth/login",Map.of("email",email,"password","wrong password"),401);
        token = null;
        assertEquals("UP",call(GET,"/health",null,200).get("status").asText());
        call(GET,"/dashboard",null,401);
        var demo = call(POST,"/auth/demo",null,200);
        token = demo.at("/session/token").asText();
        call(GET,trip+"/snapshot",null,404);
        assertEquals(1,call(GET,"/dashboard",null,200).get("trips").size());
        trip = "/trips/"+demo.get("tripId").asLong();
        assertEquals(8000,get("/snapshot").at("/budget/spent").asInt());
        token = "invalid.token.value";
        call(GET,trip+"/snapshot",null,401);
    }
}
