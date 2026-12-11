package com.laptophub.laptophub_backend.location.service;

import com.laptophub.laptophub_backend.location.repository.*;
import com.laptophub.laptophub_backend.location.dto.response.*;
import com.laptophub.laptophub_backend.location.mapper.LocationMapper;
import com.laptophub.laptophub_backend.exception.ResourceNotFoundException;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
@Service @Transactional(readOnly=true)
public class LocationService {
 private final ProvinceRepository provinces; private final DistrictRepository districts; private final LocationMapper mapper;
 public LocationService(ProvinceRepository provinces,DistrictRepository districts,LocationMapper mapper){this.provinces=provinces;this.districts=districts;this.mapper=mapper;}
 @Cacheable("provinces") public List<ProvinceResponse> provinces(){return provinces.findAllByOrderByNameAsc().stream().map(mapper::toResponse).toList();}
 @Cacheable("districts") public List<DistrictResponse> districts(){return districts.findAllByOrderByNameAsc().stream().map(mapper::toResponse).toList();}
 @Cacheable("districtsByProvince") public List<DistrictResponse> districts(Short id){if(!provinces.existsById(id))throw new ResourceNotFoundException("Province not found");return districts.findByProvinceIdOrderByNameAsc(id).stream().map(mapper::toResponse).toList();}
}
