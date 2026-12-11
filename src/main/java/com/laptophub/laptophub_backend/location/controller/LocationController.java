package com.laptophub.laptophub_backend.location.controller;

import com.laptophub.laptophub_backend.constant.ApiConstants;
import com.laptophub.laptophub_backend.dto.ApiResponse;
import com.laptophub.laptophub_backend.location.dto.response.*;
import com.laptophub.laptophub_backend.location.service.LocationService;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController @RequestMapping(ApiConstants.API_VERSION+"/locations")
public class LocationController {
 private final LocationService service; public LocationController(LocationService service){this.service=service;}
 @GetMapping("/provinces") public ApiResponse<List<ProvinceResponse>> provinces(){return ApiResponse.success("Provinces retrieved",service.provinces());}
 @GetMapping("/districts") public ApiResponse<List<DistrictResponse>> districts(){return ApiResponse.success("Districts retrieved",service.districts());}
 @GetMapping("/provinces/{id}/districts") public ApiResponse<List<DistrictResponse>> districts(@PathVariable Short id){return ApiResponse.success("Districts retrieved",service.districts(id));}
}
