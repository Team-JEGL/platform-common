package com.github.teamjegl.common.web

import jakarta.servlet.RequestDispatcher
import jakarta.servlet.http.HttpServletRequest
import org.springframework.http.HttpStatus
import org.springframework.http.HttpStatusCode
import org.springframework.http.ProblemDetail
import java.net.URI
import java.util.Locale

open class ProblemDetails {
    fun create(
        error: CommonErrorCode,
        request: HttpServletRequest,
    ): ProblemDetail = create(error.httpStatus.value(), error.name, error.title, request)

    open fun create(
        status: Int,
        code: String,
        title: String,
        request: HttpServletRequest,
    ): ProblemDetail {
        require(status in problemStatusRange) { "Problem status must be an HTTP error" }
        require(errorCode.matches(code)) { "Problem code must use UPPER_SNAKE_CASE" }
        val path = request.getAttribute(RequestDispatcher.ERROR_REQUEST_URI) as? String ?: request.requestURI
        return ProblemDetail.forStatus(HttpStatusCode.valueOf(status)).apply {
            type = URI.create("urn:team-jegl:problem:" + code.lowercase(Locale.ROOT).replace('_', '-'))
            this.title = title
            instance = problemInstance(path)
            setProperty("code", code)
            setProperty("traceId", problemTraceId(request))
        }
    }

    internal fun forStatus(
        status: HttpStatusCode,
        request: HttpServletRequest,
    ): ProblemDetail {
        val error =
            when (status) {
                HttpStatus.BAD_REQUEST -> CommonErrorCode.VALIDATION_FAILED
                HttpStatus.UNAUTHORIZED -> CommonErrorCode.AUTH_UNAUTHENTICATED
                HttpStatus.FORBIDDEN -> CommonErrorCode.AUTH_FORBIDDEN
                HttpStatus.NOT_FOUND -> CommonErrorCode.RESOURCE_NOT_FOUND
                HttpStatus.CONFLICT -> CommonErrorCode.RESOURCE_CONFLICT
                HttpStatus.PRECONDITION_FAILED -> CommonErrorCode.PRECONDITION_FAILED
                HttpStatus.TOO_MANY_REQUESTS -> CommonErrorCode.RATE_LIMITED
                HttpStatus.INTERNAL_SERVER_ERROR -> CommonErrorCode.INTERNAL_ERROR
                HttpStatus.SERVICE_UNAVAILABLE -> CommonErrorCode.DEPENDENCY_UNAVAILABLE
                else -> null
            }
        return when {
            error != null -> create(error, request)
            status.is4xxClientError -> create(status.value(), "HTTP_CLIENT_ERROR", "HTTP client error", request)
            else -> create(status.value(), "HTTP_SERVER_ERROR", "HTTP server error", request)
        }
    }

    private companion object {
        val errorCode = Regex("[A-Z][A-Z0-9]*(?:_[A-Z0-9]+)+")

        fun problemInstance(path: String): URI =
            try {
                URI.create(path)
            } catch (_: IllegalArgumentException) {
                URI.create("/")
            }
    }
}

private const val FIRST_ERROR_STATUS = 400
private const val LAST_ERROR_STATUS = 599
internal val problemStatusRange = FIRST_ERROR_STATUS..LAST_ERROR_STATUS
