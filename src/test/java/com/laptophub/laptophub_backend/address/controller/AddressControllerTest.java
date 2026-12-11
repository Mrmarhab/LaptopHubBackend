package com.laptophub.laptophub_backend.address.controller;
import com.laptophub.laptophub_backend.address.dto.response.AddressResponse;
import com.laptophub.laptophub_backend.address.enums.AddressLabel;
import com.laptophub.laptophub_backend.address.service.AddressService;
import com.laptophub.laptophub_backend.security.audit.SecurityAuditService;
import com.laptophub.laptophub_backend.security.config.SecurityConfig;
import com.laptophub.laptophub_backend.security.ratelimit.RateLimitService;
import com.laptophub.laptophub_backend.security.service.CustomUserDetailsService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import java.util.*;
import java.time.Instant;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
@WebMvcTest(controllers=AddressController.class,properties={"app.security.swagger-public=false","app.security.rate-limit.enabled=false","spring.jackson.deserialization.fail-on-unknown-properties=true"})
@Import(SecurityConfig.class)
class AddressControllerTest {
    static final String PATH="/api/v1/addresses";
    static final String VALID="""
        {"districtId":2,"label":"HOME","recipientName":"Alex Perera","contactPhone":"0771234567","addressLine1":"25 Road","city":"Negombo","postalCode":"11500"}
        """;
    @Autowired MockMvc mvc;
    @MockitoBean AddressService service;
    @MockitoBean CustomUserDetailsService userDetailsService;
    @MockitoBean PasswordEncoder passwordEncoder;
    @MockitoBean JwtDecoder jwtDecoder;
    @MockitoBean RateLimitService rateLimitService;
    @MockitoBean SecurityAuditService securityAuditService;
    final UUID id=UUID.randomUUID();
    RequestPostProcessor actor(String role){return jwt().authorities(new SimpleGrantedAuthority("ROLE_"+role));}
    AddressResponse response(){return new AddressResponse(id,(short)2,AddressLabel.HOME,"Alex Perera","+94771234567","25 Road",null,"Negombo","11500",null,true,Instant.now(),Instant.now(),0L);}
    @Test void anonymousDenied() throws Exception {mvc.perform(get(PATH)).andExpect(status().isUnauthorized());}
    @Test void adminDenied() throws Exception {mvc.perform(get(PATH).with(actor("ADMIN"))).andExpect(status().isForbidden());}
    @Test void staffDenied() throws Exception {mvc.perform(post(PATH).with(actor("DELIVERY_STAFF")).contentType("application/json").content(VALID)).andExpect(status().isForbidden());}
    @Test void lists() throws Exception {when(service.list()).thenReturn(List.of(response()));mvc.perform(get(PATH).with(actor("CUSTOMER"))).andExpect(status().isOk()).andExpect(jsonPath("$.data[0].defaultAddress").value(true)).andExpect(header().string("Cache-Control","no-store"));}
    @Test void creates() throws Exception {when(service.create(any())).thenReturn(response());mvc.perform(post(PATH).with(actor("CUSTOMER")).contentType("application/json").content(VALID)).andExpect(status().isCreated()).andExpect(header().string("Location",PATH+"/"+id));}
    @Test void retrieves() throws Exception {when(service.get(id)).thenReturn(response());mvc.perform(get(PATH+"/"+id).with(actor("CUSTOMER"))).andExpect(status().isOk()).andExpect(jsonPath("$.data.id").value(id.toString()));}
    @Test void updates() throws Exception {when(service.update(eq(id),any())).thenReturn(response());mvc.perform(put(PATH+"/"+id).with(actor("CUSTOMER")).contentType("application/json").content(VALID)).andExpect(status().isOk());}
    @Test void deletes() throws Exception {mvc.perform(delete(PATH+"/"+id).with(actor("CUSTOMER"))).andExpect(status().isOk());verify(service).delete(id);}
    @Test void setsDefault() throws Exception {when(service.setDefault(id)).thenReturn(response());mvc.perform(patch(PATH+"/"+id+"/default").with(actor("CUSTOMER"))).andExpect(status().isOk());}
    @Test void invalidPostalCode() throws Exception {mvc.perform(post(PATH).with(actor("CUSTOMER")).contentType("application/json").content(VALID.replace("11500","ABC"))).andExpect(status().isBadRequest());verifyNoInteractions(service);}
    @Test void ownerInjectionRejected() throws Exception {mvc.perform(post(PATH).with(actor("CUSTOMER")).contentType("application/json").content(VALID.strip().replace("{","{\"userAccountId\":\""+id+"\","))).andExpect(status().isBadRequest());verifyNoInteractions(service);}
    @Test void invalidUuidRejected() throws Exception {mvc.perform(get(PATH+"/bad-id").with(actor("CUSTOMER"))).andExpect(status().isBadRequest());verifyNoInteractions(service);}
}
