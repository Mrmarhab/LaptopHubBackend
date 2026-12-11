package com.laptophub.laptophub_backend.location.mapper;

import com.laptophub.laptophub_backend.location.entity.*;
import com.laptophub.laptophub_backend.location.dto.response.*;
import org.mapstruct.Mapper;
@Mapper(componentModel="spring") public interface LocationMapper { ProvinceResponse toResponse(Province p); DistrictResponse toResponse(District d); }
