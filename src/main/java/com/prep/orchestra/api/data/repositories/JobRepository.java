package com.prep.orchestra.api.data.repositories;

import com.prep.orchestra.api.data.entities.Job;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface JobRepository extends JpaRepository<Job, Long> {

    @Query("""
        SELECT o FROM Job o
        WHERE (:cursor IS NULL OR o.id > :cursor)
        ORDER BY o.id ASC
    """)
    List<Job> fetchPage(@Param("cursor") Long cursor, Pageable pageable);


}
