package com.laptophub.laptophub_backend.address.mapper;
import com.laptophub.laptophub_backend.address.entity.Address;
import com.laptophub.laptophub_backend.address.enums.AddressLabel;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
class AddressMapperTest {
    @Test void mapsAddress() {
        var a = Address.create(UUID.randomUUID(),(short)2,AddressLabel.HOME,"Alex Perera","+94771234567","25 Road",null,"Negombo","11500",null,true);
        var dto = Mappers.getMapper(AddressMapper.class).toResponse(a);
        assertEquals(a.getDistrictId(),dto.districtId());
        assertEquals(a.getRecipientName(),dto.recipientName());
        assertEquals(a.getContactPhone(),dto.contactPhone());
        assertTrue(dto.defaultAddress());
        assertEquals(a.getVersion(),dto.version());
    }
}
