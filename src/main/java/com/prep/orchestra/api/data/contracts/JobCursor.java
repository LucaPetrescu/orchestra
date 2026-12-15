package com.prep.orchestra.api.data.contracts;

import com.prep.orchestra.api.data.entities.Job;
import com.prep.orchestra.api.exceptions.InvalidCursorException;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;

/**
 * Opaque keyset cursor: the (created_at, id) of the last row returned.
 * Base64url of "epochMillis:id" so clients cannot depend on its shape.
 */
public record JobCursor(Instant createdAt, long id) {

    public static String encode(Job job) {
        String raw = job.getCreatedAt().toEpochMilli() + ":" + job.getId();
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(raw.getBytes(StandardCharsets.UTF_8));
    }

    public static JobCursor decode(String cursor) {
        try {
            String raw = new String(Base64.getUrlDecoder().decode(cursor), StandardCharsets.UTF_8);
            String[] parts = raw.split(":");
            if (parts.length != 2) {
                throw new IllegalArgumentException("bad cursor");
            }
            return new JobCursor(
                    Instant.ofEpochMilli(Long.parseLong(parts[0])),
                    Long.parseLong(parts[1]));
        } catch (RuntimeException e) {
            throw new InvalidCursorException("cursor is not valid");
        }
    }
}
