package com.prep.orchestra.api.services;

import com.prep.orchestra.api.data.entities.Job;
import com.prep.orchestra.api.data.repositories.JobRepository;
import com.prep.orchestra.api.data.contracts.JobCursor;
import com.prep.orchestra.api.data.contracts.JobRequest;
import com.prep.orchestra.api.data.contracts.JobResponse;
import com.prep.orchestra.api.data.contracts.PageResponse;
import com.prep.orchestra.api.data.enums.JobStatus;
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
    public PageResponse<JobResponse> findAll(Long tenantId, JobStatus status, String cursor, int size) {
        int limit = Math.clamp(size, 1, 100);
        Pageable pageable = PageRequest.of(0, limit + 1);

        List<Job> fetchedJobs = (cursor == null || cursor.isBlank())
                ? jobRepository.findFirstPage(tenantId, status, pageable)
                : fetchAfter(tenantId, status, cursor, pageable);

        boolean hasNext = fetchedJobs.size() > limit;
        List<Job> page = hasNext ? fetchedJobs.subList(0, limit) : fetchedJobs;

        String nextCursor = hasNext ? JobCursor.encode(page.getLast()) : null;
        List<JobResponse> items = page.stream().map(JobResponse::from).toList();

        return new PageResponse<>(items, nextCursor);
    }

    private List<Job> fetchAfter(Long tenantId, JobStatus status, String cursor, Pageable pageable) {
        JobCursor decoded = JobCursor.decode(cursor);
        return jobRepository.findPageAfter(tenantId, status, decoded.createdAt(), decoded.id(), pageable);
    }
}
