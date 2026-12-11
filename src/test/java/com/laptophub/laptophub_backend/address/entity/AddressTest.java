package com.laptophub.laptophub_backend.address.entity;

import com.laptophub.laptophub_backend.address.enums.AddressLabel;
import org.junit.jupiter.api.Test;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
class AddressTest {
 private Address create(){return Address.create(UUID.randomUUID(),(short)1,AddressLabel.HOME,"Test User","+94771234567","  Road  ",null,"Colombo","00100",null,true);}
 @Test void normalize(){var a=create();assertEquals("Road",a.getAddressLine1());assertEquals("00100",a.getPostalCode());assertNull(a.getId());}
 @Test void defaultFlag(){var a=create();assertTrue(a.isDefaultAddress());a.setDefaultAddress(false);assertFalse(a.isDefaultAddress());}
 @Test void invalidPhone(){var a=create();assertThrows(IllegalArgumentException.class,()->a.update((short)1,AddressLabel.HOME,"Test User","123","Road",null,"Colombo","00100",null));}
 @Test void atomicUpdate(){var a=create();assertThrows(IllegalArgumentException.class,()->a.update((short)1,AddressLabel.OFFICE,"New User","+94771234567","New Road",null,"Colombo","bad",null));assertEquals("Road",a.getAddressLine1());assertEquals(AddressLabel.HOME,a.getLabel());}
}
