package com.laptophub.laptophub_backend.security.integration;


import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

/** Uses only the isolated PostgreSQL fixture from Phase 03. */
class AdminUserSecurityIntegrationTest extends SecurityIntegrationSupport {
    static final String PATH="/api/v1/admin/users";
    Account admin() throws Exception {
        Account account=register();
        assertEquals(1,jdbc.update("UPDATE laptophub.user_accounts SET role='ADMIN' WHERE id=?",account.id()));
        return account;
    }
    Reply patch(String suffix,String token) throws Exception {return request("PATCH",PATH+suffix,token,null,Map.of());}
    Map<String,String> staffBody(String email){return Map.of("email",email,"phoneNumber","0771234567","firstName","Alex","lastName","Perera","password",PASSWORD,"confirmPassword",PASSWORD);}
    @Test void anonymousAndCustomerDenied() throws Exception {get(PATH,null).expect(401);get(PATH,login(register()).access()).expect(403);}
    @Test void listSearchAndProjection() throws Exception {
        Account customer=register();String token=login(admin()).access();
        var result=get(PATH+"?search="+customer.email().split("@")[0]+"&role=CUSTOMER&enabled=true&size=1",token);result.expect(200);
        assertEquals(1,result.data().path("totalElements").asInt());
        var row=result.data().path("content").get(0);assertEquals(customer.id().toString(),row.path("id").asText());
        assertFalse(row.has("passwordHash"));assertFalse(row.has("credentialVersion"));
    }
    @Test void invalidSortAndPageRejected() throws Exception {String token=login(admin()).access();get(PATH+"?sortBy=passwordHash",token).expect(400);get(PATH+"?size=101",token).expect(400);}
    @Test void createsStaffAndAudit() throws Exception {
        Account actor=admin();String token=login(actor).access();String email=UUID.randomUUID()+"@example.test";
        Reply created=request("POST",PATH+"/delivery-staff",token,staffBody(email),Map.of());created.expect(201);
        UUID id=UUID.fromString(created.data().path("id").asText());assertEquals("DELIVERY_STAFF",created.data().path("role").asText());
        assertTrue(created.data().path("profileComplete").asBoolean());assertFalse(created.data().path("emailVerified").asBoolean());
        assertEquals(1L,jdbc.queryForObject("SELECT count(*) FROM laptophub.admin_account_audit_events WHERE actor_account_id=? AND target_account_id=? AND action='DELIVERY_STAFF_CREATED'",Long.class,actor.id(),id));
        request("POST",PATH+"/delivery-staff",token,staffBody(email),Map.of()).expect(409);
        var staff=login(new Account(id,email,"+94771234567"));get(PATH,staff.access()).expect(403);
    }
    @Test void disableRevokesSessionsAndEnableDoesNotRestoreThem() throws Exception {
        Account customer=register();Session original=login(customer);Account actor=admin();String token=login(actor).access();
        patch("/"+customer.id()+"/disable",token).expect(200);
        get("/api/v1/users/me",original.access()).expect(401);refresh(original.refresh()).expect(401);loginReply(customer,PASSWORD).expect(401);
        patch("/"+customer.id()+"/disable",token).expect(200);
        assertEquals(1L,jdbc.queryForObject("SELECT count(*) FROM laptophub.admin_account_audit_events WHERE actor_account_id=? AND target_account_id=? AND action='ACCOUNT_DISABLED'",Long.class,actor.id(),customer.id()));
        patch("/"+customer.id()+"/enable",token).expect(200);
        get("/api/v1/users/me",original.access()).expect(401);refresh(original.refresh()).expect(401);login(customer);
    }
    @Test void cannotManageAdminOrSelf() throws Exception {Account actor=admin(),other=admin();String token=login(actor).access();get(PATH+"/"+other.id(),token).expect(404);patch("/"+other.id()+"/disable",token).expect(404);patch("/"+actor.id()+"/disable",token).expect(404);}
    @Test void profileAndAddressAudit() throws Exception {
        Account customer=register();String token=login(customer).access();
        request("PUT","/api/v1/users/me/profile",token,Map.of("firstName","Alex","lastName","Perera"),Map.of()).expect(200);
        var created=request("POST","/api/v1/addresses",token,Map.of("districtId",2,"label","HOME","recipientName","Alex Perera","contactPhone","0771234567","addressLine1","25 Road","city","Negombo","postalCode","11500"),Map.of());created.expect(201);
        request("DELETE","/api/v1/addresses/"+created.data().path("id").asText(),token,null,Map.of()).expect(200);
        assertEquals(3L,jdbc.queryForObject("SELECT count(*) FROM laptophub.security_audit_events WHERE user_account_id=? AND event_type IN ('PROFILE_UPDATED','ADDRESS_CREATED','ADDRESS_DELETED')",Long.class,customer.id()));
    }
    @Test void concurrentStaffCreationUsesUniqueEmailConstraint() throws Exception {
        String first=login(admin()).access(), second=login(admin()).access();
        String email=UUID.randomUUID()+"@example.test";
        try(var pool=java.util.concurrent.Executors.newFixedThreadPool(2)) {
            var start=new java.util.concurrent.CountDownLatch(1);
            var a=pool.submit(()->{start.await();return request("POST",PATH+"/delivery-staff",first,staffBody(email),Map.of()).status();});
            var b=pool.submit(()->{start.await();return request("POST",PATH+"/delivery-staff",second,staffBody(email),Map.of()).status();});
            start.countDown();
            assertEquals(List.of(201,409),java.util.stream.Stream.of(a.get(40,java.util.concurrent.TimeUnit.SECONDS),b.get(40,java.util.concurrent.TimeUnit.SECONDS)).sorted().toList());
        }
        assertEquals(1L,jdbc.queryForObject("SELECT count(*) FROM laptophub.user_accounts WHERE email=?",Long.class,email));
    }
}
