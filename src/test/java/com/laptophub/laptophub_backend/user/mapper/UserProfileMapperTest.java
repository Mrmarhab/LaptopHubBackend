package com.laptophub.laptophub_backend.user.mapper;

import com.laptophub.laptophub_backend.auth.entity.UserAccount;
import com.laptophub.laptophub_backend.user.entity.UserProfile;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
class UserProfileMapperTest {
    private final UserProfileMapper mapper = Mappers.getMapper(UserProfileMapper.class);
    @Test void incompleteProfile() {
        var result = mapper.toCurrentUserResponse(UserAccount.createCustomer("test@example.test", "hash"), null);
        assertFalse(result.profileComplete()); assertNull(result.profile());
    }
    @Test void mapsProfileNames() {
        var profile = UserProfile.create(UUID.randomUUID(), "Alex", "Perera");
        var result = mapper.toProfileResponse(profile);
        assertEquals("Alex", result.firstName()); assertEquals("Perera", result.lastName());
    }
    @Test void completeProfile() {
        var account = UserAccount.createCustomer("test@example.test", "hash");
        var result = mapper.toCurrentUserResponse(account, UserProfile.create(UUID.randomUUID(), "Alex", "Perera"));
        assertTrue(result.profileComplete()); assertEquals("test@example.test", result.email());
    }
}
