package com.prep.orchestra.api.services;

import com.prep.orchestra.api.data.entities.Job;
import com.prep.orchestra.api.data.repositories.JobRepository;
import com.prep.orchestra.api.data.responses.JobRequest;
import com.prep.orchestra.api.data.responses.JobResponse;
import com.prep.orchestra.api.data.responses.PageResponse;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.NoSuchElementException;

@Service
public class JobService {

    private final JobRepository jobRepository;

    public JobService(JobRepository jobRepository) {
        this.jobRepository = jobRepository;
    }

    @Transactional
    public JobResponse create(JobRequest request) {
        Job saved = jobRepository.save(new Job(request.jobType(), request.jobStatus()));
        return JobResponse.from(saved);
    }

    @Transactional
    public JobResponse findById(Long id) {
        return jobRepository.findById(id).map(JobResponse::from).orElseThrow(NoSuchElementException::new);
    }

    @Transactional(readOnly = true)
    public PageResponse<JobResponse> findAll(Long cursor, int size) {
        int limit = Math.clamp(size, 1, 100);

        boolean hasNext = false;

        Pageable pageable = PageRequest.of(0, limit + 1);
        List<Job> fetchedJobs = jobRepository.fetchPage(cursor, pageable);

        if(fetchedJobs.size() > limit) {
            hasNext = true;
        }

        Long nextCursor = null;

        List<JobResponse> fetchedJobsResponse = fetchedJobs.stream().map(JobResponse::from).toList();
        if(hasNext) {
            nextCursor = fetchedJobs.getLast().getId();
        }

        return new PageResponse<>(fetchedJobsResponse, nextCursor);
    }
}
