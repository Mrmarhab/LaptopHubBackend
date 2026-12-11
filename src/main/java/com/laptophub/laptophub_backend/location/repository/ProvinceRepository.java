package com.laptophub.laptophub_backend.location.repository;

import com.laptophub.laptophub_backend.location.entity.Province;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface ProvinceRepository extends JpaRepository<Province,Short> { List<Province> findAllByOrderByNameAsc();  }
