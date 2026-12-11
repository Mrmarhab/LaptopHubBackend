package com.laptophub.laptophub_backend.address.service;
import com.laptophub.laptophub_backend.address.dto.request.*;
import com.laptophub.laptophub_backend.address.entity.Address;
import com.laptophub.laptophub_backend.address.enums.AddressLabel;
import com.laptophub.laptophub_backend.address.mapper.AddressMapper;
import com.laptophub.laptophub_backend.address.repository.AddressRepository;
import com.laptophub.laptophub_backend.auth.entity.UserAccount;
import com.laptophub.laptophub_backend.auth.enums.Role;
import com.laptophub.laptophub_backend.auth.repository.UserAccountRepository;
import com.laptophub.laptophub_backend.exception.*;
import com.laptophub.laptophub_backend.location.repository.DistrictRepository;
import com.laptophub.laptophub_backend.security.principal.AuthenticatedUser;
import com.laptophub.laptophub_backend.security.service.CurrentUserService;
import org.junit.jupiter.api.*;
import org.mockito.ArgumentCaptor;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class AddressServiceTest {
    AddressRepository addresses;
    UserAccountRepository accounts;
    DistrictRepository districts;
    CurrentUserService current;
    AddressMapper mapper;
    AddressService service;
    UUID owner, id;
    UserAccount account;
    @BeforeEach void setup() {
        addresses=mock(AddressRepository.class); accounts=mock(UserAccountRepository.class);
        districts=mock(DistrictRepository.class); current=mock(CurrentUserService.class); mapper=mock(AddressMapper.class);
        service=new AddressService(addresses,accounts,districts,current,mapper);
        owner=UUID.randomUUID(); id=UUID.randomUUID(); account=UserAccount.createCustomer("a@example.test","hash");
        when(current.getCurrentUser()).thenReturn(new AuthenticatedUser(owner,UUID.randomUUID(),Role.CUSTOMER,0));
        when(accounts.findById(owner)).thenReturn(Optional.of(account));
        when(accounts.findByIdForUpdate(owner)).thenReturn(Optional.of(account));
        when(districts.existsById((short)2)).thenReturn(true);
        when(addresses.saveAndFlush(any(Address.class))).thenAnswer(i -> i.getArgument(0));
    }
    CreateAddressRequest create(boolean def) {return new CreateAddressRequest((short)2,AddressLabel.HOME,"Alex Perera","0771234567","25 Road",null,"Negombo","11500",null,def);}
    UpdateAddressRequest update() {return new UpdateAddressRequest((short)2,AddressLabel.OFFICE,"Alex Perera","0771234567","26 Road",null,"Negombo","11500",null);}
    Address existing(boolean def) {return Address.create(owner,(short)2,AddressLabel.HOME,"Alex Perera","+94771234567","25 Road",null,"Negombo","11500",null,def);}
    @Test void firstAddressAlwaysDefault() {
        service.create(create(false));
        var captor=ArgumentCaptor.forClass(Address.class); verify(addresses).saveAndFlush(captor.capture());
        assertTrue(captor.getValue().isDefaultAddress()); assertEquals(owner,captor.getValue().getUserAccountId());
        assertEquals("+94771234567",captor.getValue().getContactPhone()); verify(accounts).findByIdForUpdate(owner);
    }
    @Test void laterAddressNotDefault() {
        when(addresses.countByUserAccountId(owner)).thenReturn(1L); service.create(create(false));
        var captor=ArgumentCaptor.forClass(Address.class); verify(addresses).saveAndFlush(captor.capture()); assertFalse(captor.getValue().isDefaultAddress());
    }
    @Test void sixthAddressRejected() {
        when(addresses.countByUserAccountId(owner)).thenReturn(5L);
        assertThrows(ConflictException.class,()->service.create(create(true))); verify(addresses,never()).saveAndFlush(any());
    }
    @Test void rejectsInvalidDistrict() {
        when(districts.existsById((short)2)).thenReturn(false);
        assertThrows(BadRequestException.class,()->service.create(create(false))); verify(addresses,never()).saveAndFlush(any());
    }
    @Test void otherOwnersAddressNotFound() {assertThrows(ResourceNotFoundException.class,()->service.get(id)); verify(addresses).findByIdAndUserAccountId(id,owner);}
    @Test void cannotDeleteOtherOwnersAddress() {assertThrows(ResourceNotFoundException.class,()->service.delete(id)); verify(addresses,never()).delete(any());}
    @Test void updatePreservesDefaultAndOwner() {
        var a=existing(true); when(addresses.findByIdAndUserAccountId(id,owner)).thenReturn(Optional.of(a)); service.update(id,update());
        assertTrue(a.isDefaultAddress()); assertEquals(owner,a.getUserAccountId()); assertEquals("26 Road",a.getAddressLine1());
    }
    @Test void switchesDefaultInOrder() {
        var old=existing(true); var next=existing(false);
        when(addresses.findByIdAndUserAccountId(id,owner)).thenReturn(Optional.of(next)); when(addresses.findByUserAccountIdAndDefaultAddressTrue(owner)).thenReturn(Optional.of(old));
        service.setDefault(id); assertFalse(old.isDefaultAddress()); assertTrue(next.isDefaultAddress());
        var order=inOrder(addresses); order.verify(addresses).saveAndFlush(old); order.verify(addresses).saveAndFlush(next);
    }
    @Test void alreadyDefaultIsIdempotent() {var a=existing(true);when(addresses.findByIdAndUserAccountId(id,owner)).thenReturn(Optional.of(a));service.setDefault(id);verify(addresses,never()).saveAndFlush(any());}
    @Test void deletionPromotesOldest() {
        var a=existing(true);var next=existing(false);when(addresses.findByIdAndUserAccountId(id,owner)).thenReturn(Optional.of(a));when(addresses.findFirstByUserAccountIdOrderByCreatedAtAscIdAsc(owner)).thenReturn(Optional.of(next));
        service.delete(id);assertTrue(next.isDefaultAddress());var order=inOrder(addresses);order.verify(addresses).delete(a);order.verify(addresses).flush();order.verify(addresses).saveAndFlush(next);
    }
    @Test void deleteLastAddress() {var a=existing(true);when(addresses.findByIdAndUserAccountId(id,owner)).thenReturn(Optional.of(a));service.delete(id);verify(addresses).delete(a);verify(addresses,never()).saveAndFlush(any());}
    @Test void rejectsAdmin() {when(current.getCurrentUser()).thenReturn(new AuthenticatedUser(owner,UUID.randomUUID(),Role.ADMIN,0));assertThrows(ForbiddenException.class,()->service.list());verifyNoInteractions(addresses);}
    @Test void rejectsDisabledAccount() {account.disable();assertThrows(UnauthorizedException.class,()->service.create(create(false)));verifyNoInteractions(addresses);}
    @Test void rejectsStaleCredentials() {account.invalidateCredentials();assertThrows(UnauthorizedException.class,()->service.list());verifyNoInteractions(addresses);}
}
