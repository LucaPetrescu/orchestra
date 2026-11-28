package com.prep.orchestra.api.controllers;

import com.prep.orchestra.api.data.entities.Job;
import com.prep.orchestra.api.data.responses.JobRequest;
import com.prep.orchestra.api.data.responses.JobResponse;
import com.prep.orchestra.api.data.responses.PageResponse;
import com.prep.orchestra.api.services.JobService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/api/v1/jobs")
public class JobController {

    private final JobService jobService;

    public JobController(JobService jobService) {
        this.jobService = jobService;
    }

    @GetMapping("/hello-world")
    public ResponseEntity<String> helloWorld() {
        return new ResponseEntity<String>("Hello World!", HttpStatus.OK);
    }

    @PostMapping
    public ResponseEntity<Void> submitJob(@RequestBody Job job) {
        JobRequest jobRequest = new JobRequest(job.getJobType(), job.getJobStatus());
        jobService.create(jobRequest);

        return ResponseEntity.noContent().build();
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
