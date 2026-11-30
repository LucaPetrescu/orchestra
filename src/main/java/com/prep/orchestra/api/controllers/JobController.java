package com.prep.orchestra.api.controllers;

import com.prep.orchestra.api.data.entities.Job;
import com.prep.orchestra.api.data.responses.JobRequest;
import com.prep.orchestra.api.data.responses.JobResponse;
import com.prep.orchestra.api.data.responses.PageResponse;
import com.prep.orchestra.api.services.IdempotencyService;
import com.prep.orchestra.api.services.JobService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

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
    public ResponseEntity<?> submitJob(@RequestBody Job job, @RequestHeader("Idempotency-Key") String idempotencyKey) {
        JobRequest jobRequest = new JobRequest(job.getJobType(), job.getJobStatus());

        return idempotencyService.executeIdempotent(idempotencyKey, jobRequest, () -> ResponseEntity.status(HttpStatus.CREATED).body(jobService.create(jobRequest)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<JobResponse> getJobById(@PathVariable Long id)  {
        return ResponseEntity.ok(jobService.findById(id));
    }

    @GetMapping
    public ResponseEntity<PageResponse<JobResponse>> getJobs(@RequestParam(required = false) Long cursor, @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(jobService.findAll(cursor, size));
    }

}
