package com.laptophub.laptophub_backend.security.integration;

import com.laptophub.laptophub_backend.address.repository.AddressRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
class AddressRepositoryRegressionTest extends SecurityIntegrationSupport {
    @Autowired AddressRepository addresses;
    private UUID create(String token,boolean def) throws Exception {
        var r=request("POST","/api/v1/addresses",token,Map.of("districtId",2,"label","HOME","recipientName","Alex Perera","contactPhone","0771234567","addressLine1","25 Road","city","Negombo","postalCode","11500","defaultAddress",def),Map.of());
        r.expect(201);return UUID.fromString(r.data().path("id").asText());
    }
    @Test void scopedQueriesExcludeOtherAccounts() throws Exception {
        var a=register();var b=register();UUID id=create(login(a).access(),false);create(login(b).access(),false);
        assertTrue(addresses.findByIdAndUserAccountId(id,a.id()).isPresent());assertTrue(addresses.findByIdAndUserAccountId(id,b.id()).isEmpty());assertEquals(1,addresses.countByUserAccountId(a.id()));
    }
    @Test void defaultFirstAndOldestQuery() throws Exception {
        var a=register();var token=login(a).access();UUID first=create(token,false);UUID second=create(token,true);
        var list=addresses.findByUserAccountIdOrderByDefaultAddressDescCreatedAtAscIdAsc(a.id());assertEquals(second,list.getFirst().getId());
        assertEquals(second,addresses.findByUserAccountIdAndDefaultAddressTrue(a.id()).orElseThrow().getId());
        assertEquals(first,addresses.findFirstByUserAccountIdOrderByCreatedAtAscIdAsc(a.id()).orElseThrow().getId());
    }
    @Test void partialUniqueIndexRejectsSecondDefault() throws Exception {
        var a=register();var token=login(a).access();create(token,false);UUID second=create(token,false);
        assertThrows(org.springframework.dao.DataIntegrityViolationException.class,()->jdbc.update("UPDATE laptophub.addresses SET is_default=true WHERE id=?",second));
        assertEquals(1L,jdbc.queryForObject("SELECT count(*) FROM laptophub.addresses WHERE user_account_id=? AND is_default",Long.class,a.id()));
    }
}
