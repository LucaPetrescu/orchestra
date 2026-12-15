package com.prep.orchestra.api.data.repositories;

import com.prep.orchestra.api.data.entities.Job;
import com.prep.orchestra.api.data.enums.JobStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
public interface JobRepository extends JpaRepository<Job, Long> {

    // First page: filter + order match jobs_tenant_status_created_idx exactly.
    @Query("""
        SELECT j FROM Job j
        WHERE j.tenantId = :tenantId
          AND j.jobStatus = :status
        ORDER BY j.createdAt DESC, j.id DESC
        """)
    List<Job> findFirstPage(@Param("tenantId") Long tenantId,
                            @Param("status") JobStatus status,
                            Pageable pageable);

    // Next pages: same order, seeking past the (createdAt, id) of the last row returned.
    @Query("""
        SELECT j FROM Job j
        WHERE j.tenantId = :tenantId
          AND j.jobStatus = :status
          AND (j.createdAt < :createdAt
               OR (j.createdAt = :createdAt AND j.id < :id))
        ORDER BY j.createdAt DESC, j.id DESC
        """)
    List<Job> findPageAfter(@Param("tenantId") Long tenantId,
                            @Param("status") JobStatus status,
                            @Param("createdAt") Instant createdAt,
                            @Param("id") Long id,
                            Pageable pageable);
}
