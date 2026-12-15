package com.prep.orchestra.api.data.entities;

import com.prep.orchestra.api.data.enums.JobStatus;
import com.prep.orchestra.api.data.enums.JobType;
import jakarta.persistence.*;

import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import tools.jackson.databind.JsonNode;

import java.time.Instant;

@Entity
@Getter
@Table(name = "jobs")
@NoArgsConstructor
public class Job {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id")
    private Long tenantId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb", nullable = false)
    private JsonNode payload;

    @Column(name = "idempotency_key", length = 255)
    private String idempotencyKey;

    @Version
    private long version;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 32)
    private JobType jobType;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 16)
    private JobStatus jobStatus;

    @CreationTimestamp
    private Instant createdAt;

    public Job(JobType jobType, JobStatus jobStatus) {
        this.jobType = jobType;
        this.jobStatus = jobStatus;
    }

    public void transitionTo(JobStatus next) {
        this.jobStatus = next;
    }
}
