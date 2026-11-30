package com.prep.orchestra.api.services;

import com.prep.orchestra.api.data.entities.IdempotencyRecord;
import com.prep.orchestra.api.data.enums.IdempotencyStatus;
import com.prep.orchestra.api.data.repositories.IdempotencyRecordRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Optional;
import java.util.function.Supplier;

@Service
public class IdempotencyService {

    private final IdempotencyRecordRepository repository;
    private final ObjectMapper objectMapper;

    public IdempotencyService(IdempotencyRecordRepository repository, ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public <T>ResponseEntity<?> executeIdempotent(
            String idempotencyKey,
            Object requestBody,
            Supplier<ResponseEntity<T>> operation) {

            String requestHash = hash(requestBody);
            Optional<IdempotencyRecord> existing = repository.findById(idempotencyKey);

        if (existing.isPresent()) {
            IdempotencyRecord record = existing.get();

            if (!record.getRequestHash().equals(requestHash)) {
                return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).build();
            }
            if (record.getStatus() == IdempotencyStatus.IN_PROGRESS) {
                return ResponseEntity.status(HttpStatus.CONFLICT).build();
            }

            return replayResponse(record);
        }

        IdempotencyRecord record = new IdempotencyRecord(idempotencyKey, requestHash, IdempotencyStatus.IN_PROGRESS);
        try {
            repository.saveAndFlush(record);
        } catch (DataIntegrityViolationException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).build();
        }

        ResponseEntity<T> response = operation.get();

        record.setStatus(IdempotencyStatus.COMPLETED);
        record.setResponseStatus(response.getStatusCode().value());
        record.setResponseBody(serialize(response.getBody()));
        repository.save(record);

        return response;

    }

    private String hash(Object requestBody) {
        try {
            byte[] json = objectMapper.writeValueAsBytes(requestBody);
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(json));
        } catch (JacksonException | NoSuchAlgorithmException e) {
            throw new IllegalStateException("Request could not be hashed", e);
        }
    }

    private String serialize(Object body) {
        try {
            return objectMapper.writeValueAsString(body);
        } catch (JacksonException e) {
            throw new IllegalStateException("Response could not be serialized", e);
        }
    }

    private ResponseEntity<?> replayResponse(IdempotencyRecord record) {
        try {
            Object body = objectMapper.readValue(record.getResponseBody(), Object.class);
            return ResponseEntity.status(record.getResponseStatus()).body(body);
        } catch (JacksonException e) {
            throw new IllegalStateException("Response could not be restored", e);
        }
    }
}
