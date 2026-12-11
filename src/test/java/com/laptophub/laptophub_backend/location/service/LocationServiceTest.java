package com.laptophub.laptophub_backend.location.service;

import com.laptophub.laptophub_backend.location.repository.*;
import com.laptophub.laptophub_backend.location.mapper.LocationMapper;
import com.laptophub.laptophub_backend.exception.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;
class LocationServiceTest {
 private final ProvinceRepository provinces=mock(ProvinceRepository.class);private final DistrictRepository districts=mock(DistrictRepository.class);private final LocationService service=new LocationService(provinces,districts,mock(LocationMapper.class));
 @Test void provinces(){when(provinces.findAllByOrderByNameAsc()).thenReturn(List.of());assertTrue(service.provinces().isEmpty());verify(provinces).findAllByOrderByNameAsc();}
 @Test void missingProvince(){assertThrows(ResourceNotFoundException.class,()->service.districts((short)99));verifyNoInteractions(districts);}
 @Test void filter(){when(provinces.existsById((short)1)).thenReturn(true);when(districts.findByProvinceIdOrderByNameAsc((short)1)).thenReturn(List.of());assertTrue(service.districts((short)1).isEmpty());verify(districts).findByProvinceIdOrderByNameAsc((short)1);}
}
