package com.github.teamjegl.common.web

import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.slf4j.MDC
import org.springframework.core.Ordered
import org.springframework.core.annotation.Order
import org.springframework.web.filter.OncePerRequestFilter
import java.util.UUID

private const val TRACE_KEY = "traceId"
private const val TRACE_ATTRIBUTE = "com.github.teamjegl.common.web.traceId"
private val traceIdPattern = Regex("[0-9a-f]{32}")
private val traceParentPattern = Regex("00-([0-9a-f]{32})-([0-9a-f]{16})-[0-9a-f]{2}")

private fun String.validTraceId(): Boolean = traceIdPattern.matches(this) && any { it != '0' }

private fun HttpServletRequest.incomingTraceId(): String? {
    val match = getHeader("traceparent")?.let(traceParentPattern::matchEntire) ?: return null
    val (_, traceId, spanId) = match.groupValues
    return traceId.takeIf { it.validTraceId() && spanId.any { digit -> digit != '0' } }
}

internal fun problemTraceId(request: HttpServletRequest): String =
    (
        MDC.get(TRACE_KEY)?.takeIf { it.validTraceId() }
            ?: request.getAttribute(TRACE_ATTRIBUTE) as? String
            ?: request.incomingTraceId()
            ?: UUID.randomUUID().toString().replace("-", "")
    ).also { request.setAttribute(TRACE_ATTRIBUTE, it) }

@Order(Ordered.HIGHEST_PRECEDENCE + 2)
open class ProblemTraceFilter : OncePerRequestFilter() {
    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain,
    ) {
        val previous = MDC.get(TRACE_KEY)
        MDC.put(TRACE_KEY, problemTraceId(request))
        try {
            filterChain.doFilter(request, response)
        } finally {
            if (previous == null) MDC.remove(TRACE_KEY) else MDC.put(TRACE_KEY, previous)
        }
    }
}
