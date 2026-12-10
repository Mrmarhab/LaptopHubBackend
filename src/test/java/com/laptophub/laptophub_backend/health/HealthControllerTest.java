package com.laptophub.laptophub_backend.health;

import com.laptophub.laptophub_backend.health.controller.HealthController;
import com.laptophub.laptophub_backend.health.service.HealthService;
import com.laptophub.laptophub_backend.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
class HealthControllerTest {
    @Test void returnsHealth() throws Exception {
        var mvc = MockMvcBuilders.standaloneSetup(new HealthController(new HealthService("laptophub")))
                .setControllerAdvice(new GlobalExceptionHandler()).build();
        mvc.perform(get("/api/v1/health")).andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true)).andExpect(jsonPath("$.data.status").value("UP"));
        mvc.perform(post("/api/v1/health")).andExpect(status().isMethodNotAllowed());
    }
}
