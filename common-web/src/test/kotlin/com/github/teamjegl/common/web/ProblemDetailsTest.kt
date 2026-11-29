package com.github.teamjegl.common.web

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.slf4j.MDC
import org.springframework.http.HttpStatus
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.mock.web.MockHttpServletResponse
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.setup.MockMvcBuilders
import org.springframework.test.web.servlet.setup.StandaloneMockMvcBuilder
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException
import tools.jackson.databind.json.JsonMapper

class ProblemDetailsTest {
    @Test
    fun `uses the request path and correlates the problem with the active trace`() {
        val traceId = "4bf92f3577b34da6a3ce929d0e0e4736"
        val request = MockHttpServletRequest("GET", "/api/v1/resources/42")
        request.queryString = "secret=hidden"
        request.addHeader("traceparent", "00-$traceId-00f067aa0ba902b7-01")

        ProblemTraceFilter().doFilter(request, MockHttpServletResponse()) { _, _ ->
            val problem = ProblemDetails().create(CommonErrorCode.RESOURCE_NOT_FOUND, request)

            assertThat(problem.status).isEqualTo(404)
            assertThat(problem.type.toString()).isEqualTo("urn:team-jegl:problem:resource-not-found")
            assertThat(problem.instance.toString()).isEqualTo("/api/v1/resources/42")
            assertThat(problem.properties)
                .containsEntry("code", "RESOURCE_NOT_FOUND")
                .containsEntry("traceId", traceId)
            assertThat(MDC.get("traceId")).isEqualTo(traceId)
        }
        assertThat(MDC.get("traceId")).isNull()
    }

    @Test
    fun `renders a safe Problem Details body through MVC`() {
        val mvc =
            MockMvcBuilders
                .standaloneSetup(FailingController())
                .setControllerAdvice(ProblemDetailsAdvice(ProblemDetails()))
                .addFilters<StandaloneMockMvcBuilder>(ProblemTraceFilter())
                .build()

        val response = mvc.perform(get("/api/v1/resources/42").param("secret", "hidden")).andReturn().response
        val problem = JsonMapper.builder().build().readTree(response.contentAsByteArray)

        assertThat(response.status).isEqualTo(404)
        assertThat(response.contentType).startsWith("application/problem+json")
        assertThat(problem.path("code").stringValue()).isEqualTo("RESOURCE_NOT_FOUND")
        assertThat(problem.path("instance").stringValue()).isEqualTo("/api/v1/resources/42")
        assertThat(problem.path("traceId").stringValue()).matches("[0-9a-f]{32}")
        assertThat(problem.has("detail")).isFalse()
    }

    @RestController
    class FailingController {
        @GetMapping("/api/v1/resources/42")
        fun resource(): String = throw ResponseStatusException(HttpStatus.NOT_FOUND, "secret exception reason")
    }
}
