package com.prep.orchestra.api.data.repositories;

import com.prep.orchestra.api.data.entities.IdempotencyRecord;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IdempotencyRecordRepository extends JpaRepository<IdempotencyRecord, String> {
}
