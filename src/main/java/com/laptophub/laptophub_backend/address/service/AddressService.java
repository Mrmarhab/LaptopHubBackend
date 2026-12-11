package com.laptophub.laptophub_backend.address.service;

import com.laptophub.laptophub_backend.address.dto.request.*;
import com.laptophub.laptophub_backend.address.dto.response.AddressResponse;
import com.laptophub.laptophub_backend.address.entity.Address;
import com.laptophub.laptophub_backend.address.mapper.AddressMapper;
import com.laptophub.laptophub_backend.address.repository.AddressRepository;
import com.laptophub.laptophub_backend.address.validation.AddressRules;
import com.laptophub.laptophub_backend.auth.entity.UserAccount;
import com.laptophub.laptophub_backend.auth.enums.Role;
import com.laptophub.laptophub_backend.auth.repository.UserAccountRepository;
import com.laptophub.laptophub_backend.enums.ErrorCode;
import com.laptophub.laptophub_backend.exception.*;
import com.laptophub.laptophub_backend.location.repository.DistrictRepository;
import com.laptophub.laptophub_backend.security.principal.AuthenticatedUser;
import com.laptophub.laptophub_backend.security.service.CurrentUserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.UUID;

@Service
public class AddressService {
    public static final int MAX_ADDRESSES = 5;
    private final AddressRepository addresses;
    private final UserAccountRepository accounts;
    private final DistrictRepository districts;
    private final CurrentUserService current;
    private final AddressMapper mapper;

    public AddressService(AddressRepository addresses, UserAccountRepository accounts,
            DistrictRepository districts, CurrentUserService current, AddressMapper mapper) {
        this.addresses = addresses;
        this.accounts = accounts;
        this.districts = districts;
        this.current = current;
        this.mapper = mapper;
    }

    @Transactional(readOnly=true)
    public List<AddressResponse> list() {
        UUID owner = owner(false);
        return addresses.findByUserAccountIdOrderByDefaultAddressDescCreatedAtAscIdAsc(owner)
                .stream().map(mapper::toResponse).toList();
    }

    @Transactional(readOnly=true)
    public AddressResponse get(UUID id) {
        return mapper.toResponse(owned(id, owner(false)));
    }

    @Transactional
    public AddressResponse create(CreateAddressRequest request) {
        UUID owner = owner(true);
        long count = addresses.countByUserAccountId(owner);
        if (count >= MAX_ADDRESSES) {
            throw new ConflictException("ADDRESS_LIMIT_EXCEEDED", "Maximum five saved addresses allowed");
        }
        requireDistrict(request.districtId());
        boolean makeDefault = count == 0 || Boolean.TRUE.equals(request.defaultAddress());
        Address address;
        try {
            address = Address.create(owner, request.districtId(), request.label(), request.recipientName(),
                    AddressRules.normalizePhone(request.contactPhone()), request.addressLine1(), request.addressLine2(),
                    request.city(), request.postalCode(), request.deliveryInstructions(), makeDefault);
        } catch (IllegalArgumentException | NullPointerException ex) {
            throw invalidAddress();
        }
        if (makeDefault) clearDefault(owner);
        return mapper.toResponse(addresses.saveAndFlush(address));
    }

    @Transactional
    public AddressResponse update(UUID id, UpdateAddressRequest request) {
        UUID owner = owner(true);
        Address address = owned(id, owner);
        requireDistrict(request.districtId());
        try {
            address.update(request.districtId(), request.label(), request.recipientName(),
                    AddressRules.normalizePhone(request.contactPhone()), request.addressLine1(), request.addressLine2(),
                    request.city(), request.postalCode(), request.deliveryInstructions());
        } catch (IllegalArgumentException | NullPointerException ex) {
            throw invalidAddress();
        }
        return mapper.toResponse(addresses.saveAndFlush(address));
    }

    @Transactional
    public AddressResponse setDefault(UUID id) {
        UUID owner = owner(true);
        Address target = owned(id, owner);
        if (target.isDefaultAddress()) return mapper.toResponse(target);
        clearDefault(owner);
        target.setDefaultAddress(true);
        return mapper.toResponse(addresses.saveAndFlush(target));
    }

    @Transactional
    public void delete(UUID id) {
        UUID owner = owner(true);
        Address target = owned(id, owner);
        boolean wasDefault = target.isDefaultAddress();
        addresses.delete(target);
        addresses.flush();
        if (wasDefault) {
            addresses.findFirstByUserAccountIdOrderByCreatedAtAscIdAsc(owner).ifPresent(next -> {
                next.setDefaultAddress(true);
                addresses.saveAndFlush(next);
            });
        }
    }

    private void clearDefault(UUID owner) {
        addresses.findByUserAccountIdAndDefaultAddressTrue(owner).ifPresent(old -> {
            old.setDefaultAddress(false);
            addresses.saveAndFlush(old);
        });
    }

    private Address owned(UUID id, UUID owner) {
        return addresses.findByIdAndUserAccountId(id, owner)
                .orElseThrow(() -> new ResourceNotFoundException("ADDRESS_NOT_FOUND", "Address not found"));
    }

    private void requireDistrict(Short id) {
        if (id == null || id <= 0 || !districts.existsById(id)) {
            throw new BadRequestException("INVALID_DISTRICT", "Invalid delivery district");
        }
    }

    private UUID owner(boolean write) {
        AuthenticatedUser actor = current.getCurrentUser();
        if (actor.role() != Role.CUSTOMER) {
            throw new ForbiddenException(
                    "Only customers can manage delivery addresses"
            );
        }
        UserAccount account = (write ? accounts.findByIdForUpdate(actor.accountId()) : accounts.findById(actor.accountId()))
                .orElseThrow(this::invalidSession);
        if (!account.isEnabled() || account.getRole() != actor.role()
                || account.getCredentialVersion() != actor.credentialVersion()) throw invalidSession();
        return actor.accountId();
    }

    private UnauthorizedException invalidSession() {
        return new UnauthorizedException(ErrorCode.INVALID_SESSION, "Authentication session is invalid");
    }
    private BadRequestException invalidAddress() {
        return new BadRequestException("INVALID_ADDRESS", "Invalid address fields");
    }
}
