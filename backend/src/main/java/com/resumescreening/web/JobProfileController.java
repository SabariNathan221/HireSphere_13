package com.resumescreening.web;

import com.resumescreening.dto.JobProfileRequest;
import com.resumescreening.dto.JobProfileResponse;
import com.resumescreening.service.JobProfileService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/job-profiles")
public class JobProfileController {

    private final JobProfileService service;

    public JobProfileController(JobProfileService service) {
        this.service = service;
    }

    @GetMapping
    public List<JobProfileResponse> list() {
        return service.list();
    }

    @GetMapping("/{id}")
    public JobProfileResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public JobProfileResponse create(@Valid @RequestBody JobProfileRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    public JobProfileResponse update(@PathVariable Long id, @Valid @RequestBody JobProfileRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
