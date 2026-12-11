package com.laptophub.laptophub_backend.security.integration;
import org.junit.jupiter.api.Test;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;

class AddressSecurityIntegrationTest extends SecurityIntegrationSupport {
    static final String PATH="/api/v1/addresses";
    Map<String,Object> body(boolean def) {
        var b=new HashMap<String,Object>();
        b.put("districtId",2);b.put("label","HOME");b.put("recipientName","Alex Perera");b.put("contactPhone","0771234567");b.put("addressLine1","25 Road");b.put("city","Negombo");b.put("postalCode","11500");b.put("defaultAddress",def);return b;
    }
    Reply create(String token,boolean def) throws Exception {return request("POST",PATH,token,body(def),Map.of());}
    String id(Reply reply){reply.expect(201);return reply.data().path("id").asText();}
    long count(Account a){return jdbc.queryForObject("SELECT count(*) FROM laptophub.addresses WHERE user_account_id=?",Long.class,a.id());}
    long defaults(Account a){return jdbc.queryForObject("SELECT count(*) FROM laptophub.addresses WHERE user_account_id=? AND is_default",Long.class,a.id());}
    @Test void firstIsDefaultAndDeletionPromotesNext() throws Exception {
        var a=register();var s=login(a);String first=id(create(s.access(),false));String second=id(create(s.access(),false));
        assertTrue(get(PATH+"/"+first,s.access()).data().path("defaultAddress").asBoolean());
        assertFalse(get(PATH+"/"+second,s.access()).data().path("defaultAddress").asBoolean());
        request("DELETE",PATH+"/"+first,s.access(),null,Map.of()).expect(200);
        assertTrue(get(PATH+"/"+second,s.access()).data().path("defaultAddress").asBoolean());assertEquals(1L,defaults(a));
        request("DELETE",PATH+"/"+second,s.access(),null,Map.of()).expect(200);assertEquals(0L,count(a));assertEquals(0L,defaults(a));
    }
    @Test void enforcesFiveAddressLimit() throws Exception {
        var a=register();var s=login(a);for(int i=0;i<5;i++)create(s.access(),false).expect(201);
        create(s.access(),false).expect(409);assertEquals(5L,count(a));assertEquals(1L,defaults(a));
    }
    @Test void rejectsCrossAccountAccess() throws Exception {
        var a=register();var b=register();var sa=login(a);var sb=login(b);String address=id(create(sa.access(),false));
        get(PATH+"/"+address,sb.access()).expect(404);
        var data=body(false);data.remove("defaultAddress");
        request("PUT",PATH+"/"+address,sb.access(),data,Map.of()).expect(404);
        request("PATCH",PATH+"/"+address+"/default",sb.access(),null,Map.of()).expect(404);
        request("DELETE",PATH+"/"+address,sb.access(),null,Map.of()).expect(404);
        assertEquals(1L,count(a));assertEquals(0L,count(b));
    }
    @Test void concurrentCreationsCannotExceedFive() throws Exception {
        var a=register();var s=login(a);for(int i=0;i<4;i++)create(s.access(),false).expect(201);
        var statuses=race(()->create(s.access(),true),()->create(s.access(),true));
        assertEquals(List.of(201,409),statuses);assertEquals(5L,count(a));assertEquals(1L,defaults(a));
    }
    @Test void concurrentDefaultSwitchesLeaveOneDefault() throws Exception {
        var a=register();var s=login(a);id(create(s.access(),false));String second=id(create(s.access(),false));String third=id(create(s.access(),false));
        var statuses=race(()->request("PATCH",PATH+"/"+second+"/default",s.access(),null,Map.of()),()->request("PATCH",PATH+"/"+third+"/default",s.access(),null,Map.of()));
        assertEquals(List.of(200,200),statuses);assertEquals(1L,defaults(a));
    }
    @Test void updateKeepsExistingDefault() throws Exception {
        var a=register();var s=login(a);String address=id(create(s.access(),false));var data=body(false);data.remove("defaultAddress");data.put("addressLine1","26 Road");
        var r=request("PUT",PATH+"/"+address,s.access(),data,Map.of());r.expect(200);assertTrue(r.data().path("defaultAddress").asBoolean());assertEquals("26 Road",r.data().path("addressLine1").asText());assertEquals(1L,count(a));
    }
    @Test void rejectsInvalidDistrict() throws Exception {var a=register();var s=login(a);var b=body(false);b.put("districtId",999);request("POST",PATH,s.access(),b,Map.of()).expect(400);assertEquals(0L,count(a));}
    @Test void rejectsAnonymous() throws Exception {get(PATH,null).expect(401);}
    private List<Integer> race(Callable<Reply> first,Callable<Reply> second) throws Exception {
        var start=new CountDownLatch(1);var pool=Executors.newFixedThreadPool(2);
        try {var f=pool.submit(()->{start.await();return first.call().status();});var g=pool.submit(()->{start.await();return second.call().status();});start.countDown();return java.util.stream.Stream.of(f.get(40,TimeUnit.SECONDS),g.get(40,TimeUnit.SECONDS)).sorted().toList();}
        finally {pool.shutdownNow();}
    }
}
