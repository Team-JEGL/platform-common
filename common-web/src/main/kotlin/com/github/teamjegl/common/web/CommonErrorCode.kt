package com.github.teamjegl.common.web

import org.springframework.http.HttpStatus

enum class CommonErrorCode(
    val httpStatus: HttpStatus,
    val title: String,
) {
    VALIDATION_FAILED(HttpStatus.BAD_REQUEST, "Validation failed"),
    PAGINATION_CURSOR_INVALID(HttpStatus.BAD_REQUEST, "Invalid pagination cursor"),
    AUTH_UNAUTHENTICATED(HttpStatus.UNAUTHORIZED, "Authentication required"),
    AUTH_INSUFFICIENT_SCOPE(HttpStatus.FORBIDDEN, "Insufficient scope"),
    AUTH_FORBIDDEN(HttpStatus.FORBIDDEN, "Access forbidden"),
    AUTH_MFA_REQUIRED(HttpStatus.FORBIDDEN, "Multi-factor authentication required"),
    RESOURCE_NOT_FOUND(HttpStatus.NOT_FOUND, "Resource not found"),
    RESOURCE_CONFLICT(HttpStatus.CONFLICT, "Resource conflict"),
    IDEMPOTENCY_REQUEST_IN_PROGRESS(HttpStatus.CONFLICT, "Idempotent request in progress"),
    PRECONDITION_FAILED(HttpStatus.PRECONDITION_FAILED, "Precondition failed"),
    IDEMPOTENCY_KEY_MISMATCH(HttpStatus.UNPROCESSABLE_CONTENT, "Idempotency key mismatch"),
    RATE_LIMITED(HttpStatus.TOO_MANY_REQUESTS, "Rate limit exceeded"),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "Internal error"),
    DEPENDENCY_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE, "Dependency unavailable"),
}
