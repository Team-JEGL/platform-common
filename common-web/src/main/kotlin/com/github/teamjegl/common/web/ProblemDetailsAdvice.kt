package com.github.teamjegl.common.web

import org.springframework.core.Ordered
import org.springframework.core.annotation.Order
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatusCode
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.context.request.ServletWebRequest
import org.springframework.web.context.request.WebRequest
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler

@Order(Ordered.LOWEST_PRECEDENCE)
@RestControllerAdvice
open class ProblemDetailsAdvice(
    private val problems: ProblemDetails,
) : ResponseEntityExceptionHandler() {
    override fun handleExceptionInternal(
        ex: Exception,
        body: Any?,
        headers: HttpHeaders,
        statusCode: HttpStatusCode,
        request: WebRequest,
    ): ResponseEntity<Any>? {
        if (request !is ServletWebRequest || !statusCode.isError) {
            return super.handleExceptionInternal(ex, body, headers, statusCode, request)
        }

        val problem = problems.forStatus(statusCode, request.request)
        return super.handleExceptionInternal(ex, problem, problemHeaders(headers), statusCode, request)
    }

    override fun handleMethodArgumentNotValid(
        ex: MethodArgumentNotValidException,
        headers: HttpHeaders,
        status: HttpStatusCode,
        request: WebRequest,
    ): ResponseEntity<Any>? {
        if (request !is ServletWebRequest) {
            return super.handleMethodArgumentNotValid(ex, headers, status, request)
        }

        val problem = problems.forStatus(status, request.request)
        val errors =
            ex.bindingResult.globalErrors.map { mapOf("pointer" to "", "code" to "INVALID_VALUE") } +
                ex.bindingResult.fieldErrors.map {
                    mapOf("pointer" to jsonPointer(it.field), "code" to "INVALID_VALUE")
                }
        problem.setProperty("errors", errors)
        return super.handleExceptionInternal(ex, problem, problemHeaders(headers), status, request)
    }

    private fun problemHeaders(headers: HttpHeaders): HttpHeaders =
        HttpHeaders().apply {
            putAll(headers)
            contentType = MediaType.APPLICATION_PROBLEM_JSON
        }

    private fun jsonPointer(field: String): String =
        field
            .replace(Regex("\\[([0-9]+)]"), ".$1")
            .split('.')
            .joinToString("/", prefix = "/") { it.replace("~", "~0").replace("/", "~1") }
}
