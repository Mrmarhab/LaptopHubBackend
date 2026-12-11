package com.laptophub.laptophub_backend.security.annotation;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import static org.junit.jupiter.api.Assertions.*;

@SpringJUnitConfig(RoleAnnotationTest.TestConfig.class)
class RoleAnnotationTest {
    @Configuration(proxyBeanMethods = false)
    @EnableMethodSecurity
    static class TestConfig {
        @Bean SecuredOperations securedOperations() { return new SecuredOperations(); }
    }
    static class SecuredOperations {
        @AdminOnly public String adminOperation() { return "ADMIN"; }
        @CustomerOnly public String customerOperation() { return "CUSTOMER"; }
        @DeliveryStaffOnly public String deliveryOperation() { return "DELIVERY_STAFF"; }
    }
    @Autowired private SecuredOperations operations;
    @Test @WithMockUser(roles = "ADMIN")
    void adminOperationAsAdmin() { assertEquals("ADMIN", operations.adminOperation()); }
    @Test @WithMockUser(roles = "CUSTOMER")
    void adminOperationAsCustomer() { assertThrows(AccessDeniedException.class, operations::adminOperation); }
    @Test @WithMockUser(roles = "DELIVERY_STAFF")
    void adminOperationAsDeliveryStaff() { assertThrows(AccessDeniedException.class, operations::adminOperation); }
    @Test @WithMockUser(roles = "ADMIN")
    void customerOperationAsAdmin() { assertThrows(AccessDeniedException.class, operations::customerOperation); }
    @Test @WithMockUser(roles = "CUSTOMER")
    void customerOperationAsCustomer() { assertEquals("CUSTOMER", operations.customerOperation()); }
    @Test @WithMockUser(roles = "DELIVERY_STAFF")
    void customerOperationAsDeliveryStaff() { assertThrows(AccessDeniedException.class, operations::customerOperation); }
    @Test @WithMockUser(roles = "ADMIN")
    void deliveryOperationAsAdmin() { assertThrows(AccessDeniedException.class, operations::deliveryOperation); }
    @Test @WithMockUser(roles = "CUSTOMER")
    void deliveryOperationAsCustomer() { assertThrows(AccessDeniedException.class, operations::deliveryOperation); }
    @Test @WithMockUser(roles = "DELIVERY_STAFF")
    void deliveryOperationAsDeliveryStaff() { assertEquals("DELIVERY_STAFF", operations.deliveryOperation()); }
    @Test void deniesAnonymous() { assertThrows(AuthenticationCredentialsNotFoundException.class, operations::adminOperation); }
}
