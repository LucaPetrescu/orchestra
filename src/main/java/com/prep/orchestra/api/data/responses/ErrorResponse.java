package com.prep.orchestra.api.data.responses;

public record ErrorResponse(String code, String message, String field) {

    public static ErrorResponse of(String code, String message, String field) {
        return new ErrorResponse(code, message, field);
    }

}
