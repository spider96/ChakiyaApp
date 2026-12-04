package com.school.schoolMngCore.controller;

import lombok.*;
import java.time.LocalDateTime;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ApiComResponse<T> {

    private static final Logger logger = LoggerFactory.getLogger(ApiComResponse.class);

    private boolean success;
    private String message;
    private T data;
    private Object errors;
    private LocalDateTime timestamp;

    /**
     * Success response with data
     */
    public static <T> ApiComResponse<T> success(String message, T data) {
        logger.info("Creating success response: {}", message);
        return ApiComResponse.<T>builder()
                .success(true)
                .message(message)
                .data(data)
                .timestamp(LocalDateTime.now())
                .build();
    }

    /**
     * Success response without data
     */
    public static ApiComResponse<Void> success(String message) {
        logger.info("Creating success response: {}", message);
        return ApiComResponse.<Void>builder()
                .success(true)
                .message(message)
                .timestamp(LocalDateTime.now())
                .build();
    }

    /**
     * Error response with detailed errors (most flexible version)
     */
    public static <E> ApiComResponse<E> error(String message, E errors) {
        logger.error("Creating error response: {} with errors: {}", message, errors);
        return ApiComResponse.<E>builder()
                .success(false)
                .message(message)
                .errors(errors)
                .timestamp(LocalDateTime.now())
                .build();
    }

    /**
     * Error response without detailed errors (most common for simple messages)
     */
    public static <T> ApiComResponse<T> error(String message) {
        return ApiComResponse.<T>error(message, null);
    }

    /**
     * Convenience method for error with no data/errors (Void type)
     */
    public static ApiComResponse<Void> errorSimple(String message) {
        return error(message, null);
    }
}