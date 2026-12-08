package com.prep.orchestra.api.data.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

@Entity
@Table(name = "tenants")
@Getter
@NoArgsConstructor
public class Tenant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    private String apiKeyHash;

    private Integer rateLimitPerSec;

    private Integer quotaPerDay;

    @CreationTimestamp
    private Instant createdAt;

}
