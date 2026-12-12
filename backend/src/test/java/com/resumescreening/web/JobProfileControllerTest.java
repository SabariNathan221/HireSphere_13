package com.resumescreening.web;

import com.resumescreening.dto.JobProfileResponse;
import com.resumescreening.exception.ApiException;
import com.resumescreening.service.JobProfileService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(JobProfileController.class)
class JobProfileControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockBean
    private JobProfileService service;

    @Test
    void createReturns201WithBody() throws Exception {
        when(service.create(any())).thenReturn(new JobProfileResponse(
                1L, "Backend", null, new BigDecimal("7.50"), List.of("Java"), List.of(), 0, Instant.now(), Instant.now(),
                com.resumescreening.core.Model.Requirements.empty(), true));

        mvc.perform(post("/api/job-profiles").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Backend\",\"minCgpa\":7.5,\"requiredSkills\":[\"Java\"]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.requiredSkills[0]").value("Java"));
    }

    @Test
    void invalidRequestReturns400WithFieldErrors() throws Exception {
        mvc.perform(post("/api/job-profiles").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\" \",\"minCgpa\":11}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.title").exists())
                .andExpect(jsonPath("$.fieldErrors.minCgpa").exists());
    }

    @Test
    void unknownProfileReturns404() throws Exception {
        when(service.get(99L)).thenThrow(ApiException.notFound("Job profile 99 was not found."));

        mvc.perform(get("/api/job-profiles/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Job profile 99 was not found."));
    }
}
