package com.laptophub.laptophub_backend.address.mapper;
import com.laptophub.laptophub_backend.address.entity.Address;
import com.laptophub.laptophub_backend.address.dto.response.AddressResponse;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel="spring", unmappedTargetPolicy=ReportingPolicy.ERROR)
public interface AddressMapper {
    AddressResponse toResponse(Address address);
}
