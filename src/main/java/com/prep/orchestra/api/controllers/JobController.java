package com.prep.orchestra.api.controllers;

import com.prep.orchestra.api.data.contracts.JobRequest;
import com.prep.orchestra.api.data.contracts.JobResponse;
import com.prep.orchestra.api.data.contracts.PageResponse;
import com.prep.orchestra.api.data.enums.JobStatus;
import com.prep.orchestra.api.services.IdempotencyService;
import com.prep.orchestra.api.services.JobService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Validated
@Controller
@RequestMapping("/api/v1/jobs")
public class JobController {

    private final JobService jobService;
    private final IdempotencyService idempotencyService;

    public JobController(JobService jobService, IdempotencyService idempotencyService) {
        this.jobService = jobService;
        this.idempotencyService = idempotencyService;
    }

    @GetMapping("/hello-world")
    public ResponseEntity<String> helloWorld() {
        return new ResponseEntity<String>("Hello World!", HttpStatus.OK);
    }

    @PostMapping
    public ResponseEntity<?> submitJob(@Valid @RequestBody JobRequest jobRequest, @RequestHeader("Idempotency-Key") @Size(min = 1, max = 255) String idempotencyKey) {
        return idempotencyService.executeIdempotent(idempotencyKey, jobRequest, () -> ResponseEntity.status(HttpStatus.CREATED).body(jobService.create(jobRequest)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<JobResponse> getJobById(@PathVariable Long id)  {
        return ResponseEntity.ok(jobService.findById(id));
    }

    @GetMapping
    public ResponseEntity<PageResponse<JobResponse>> getJobs(
            @RequestParam @Positive Long tenantId,
            @RequestParam JobStatus status,
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ResponseEntity.ok(jobService.findAll(tenantId, status, cursor, size));
    }

}
