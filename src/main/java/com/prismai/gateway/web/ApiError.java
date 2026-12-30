package com.prismai.gateway.web;

public record ApiError(ErrorDetail error) {
    public record ErrorDetail(String message, String type, String code) {}

    public static ApiError of(String message, String type) {
        return new ApiError(new ErrorDetail(message, type, type));
    }
}
