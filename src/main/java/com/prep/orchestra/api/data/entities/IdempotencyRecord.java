package com.prep.orchestra.api.data.entities;

import com.prep.orchestra.api.data.enums.IdempotencyStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

@Entity
@Table(name = "idempotency_keys")
@NoArgsConstructor
@Getter
@Setter
public class IdempotencyRecord {

    @Id
    private String idempotencyKey;

    private String requestHash;

    @Enumerated(EnumType.STRING)
    private IdempotencyStatus status;

    private Integer responseStatus;

    @Column(length = 8192)
    private String responseBody;

    @CreationTimestamp
    private Instant createdAt;

    public IdempotencyRecord(String idempotencyKey, String requestHash, IdempotencyStatus status) {
        this.idempotencyKey = idempotencyKey;
        this.requestHash = requestHash;
        this.status = status;
    }

}