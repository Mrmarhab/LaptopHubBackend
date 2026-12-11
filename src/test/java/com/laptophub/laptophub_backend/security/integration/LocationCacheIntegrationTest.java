package com.laptophub.laptophub_backend.security.integration;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.CacheManager;
import com.laptophub.laptophub_backend.location.service.LocationService;
import static org.junit.jupiter.api.Assertions.*;
class LocationCacheIntegrationTest extends SecurityIntegrationSupport {
    @Autowired CacheManager cacheManager;
    @Autowired LocationService locations;
    @Test void publicReferenceDataCounts() throws Exception {
        var p=get("/api/v1/locations/provinces",null);p.expect(200);assertEquals(9,p.data().size());
        var d=get("/api/v1/locations/districts",null);d.expect(200);assertEquals(25,d.data().size());
    }
    @Test void provinceCacheReturnsSameImmutableList() {
        var c=cacheManager.getCache("provinces");assertNotNull(c);c.clear();
        var first=locations.provinces();assertSame(first,locations.provinces());assertThrows(UnsupportedOperationException.class,()->first.clear());
    }
    @Test void districtsCacheReturnsSameList() {
        var c=cacheManager.getCache("districts");assertNotNull(c);c.clear();
        var first=locations.districts();assertEquals(25,first.size());assertSame(first,locations.districts());
    }
    @Test void districtCacheSeparatesProvinceKeys() {
        var c=cacheManager.getCache("districtsByProvince");assertNotNull(c);c.clear();
        var western=locations.districts((short)1);var northern=locations.districts((short)4);
        assertEquals(3,western.size());assertEquals(5,northern.size());assertNotSame(western,northern);assertSame(western,locations.districts((short)1));
    }
    @Test void unknownProvinceRejected() throws Exception {get("/api/v1/locations/provinces/999/districts",null).expect(404);}
}
