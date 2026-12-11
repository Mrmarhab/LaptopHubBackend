package com.laptophub.laptophub_backend.location.repository;

import com.laptophub.laptophub_backend.location.entity.District;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface DistrictRepository extends JpaRepository<District,Short> { List<District> findAllByOrderByNameAsc(); List<District> findByProvinceIdOrderByNameAsc(Short provinceId); }
