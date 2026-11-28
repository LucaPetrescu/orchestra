package com.prep.orchestra.api.data.entities;

import com.prep.orchestra.api.data.enums.JobStatus;
import com.prep.orchestra.api.data.enums.JobType;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

@Entity
@Getter
@Table(name = "jobs")
@NoArgsConstructor
public class Job {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    private JobType jobType;

    @Enumerated(EnumType.STRING)
    private JobStatus jobStatus;

    @CreationTimestamp
    private Instant createdAt;

    public Job(JobType jobType, JobStatus jobStatus) {
        this.jobType = jobType;
        this.jobStatus = jobStatus;
    }
}
