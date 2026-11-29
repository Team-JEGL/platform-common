package com.github.teamjegl.common.web

import jakarta.servlet.RequestDispatcher
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.core.MethodParameter
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.setup.MockMvcBuilders
import org.springframework.validation.BeanPropertyBindingResult
import org.springframework.validation.FieldError
import org.springframework.validation.ObjectError
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController
import tools.jackson.databind.json.JsonMapper

class ProblemDetailsMvcTest {
    private val mapper = JsonMapper.builder().build()
    private val problems = ProblemDetails()
    private val mvc =
        MockMvcBuilders
            .standaloneSetup(TestController(), ProblemErrorController(problems))
            .addPlaceholderValue("spring.web.error.path", "/error")
            .setControllerAdvice(ProblemDetailsAdvice(problems))
            .build()

    @Test
    fun `servlet error dispatch hides the exception and tolerates an invalid original request URI`() {
        val response =
            mvc.perform(
                get("/error")
                    .accept(MediaType.TEXT_HTML)
                    .requestAttr(RequestDispatcher.ERROR_STATUS_CODE, 500)
                    .requestAttr(RequestDispatcher.ERROR_REQUEST_URI, "/invalid path")
                    .requestAttr(RequestDispatcher.ERROR_MESSAGE, "private message")
                    .requestAttr(RequestDispatcher.ERROR_EXCEPTION, IllegalStateException("private message")),
            ).andReturn().response
        val problem = mapper.readTree(response.contentAsByteArray)

        assertThat(response.status).isEqualTo(500)
        assertThat(response.contentType).startsWith("application/problem+json")
        assertThat(problem.path("code").stringValue()).isEqualTo("INTERNAL_ERROR")
        assertThat(problem.path("instance").stringValue()).isEqualTo("/")
        assertThat(response.contentAsString).doesNotContain("private message", "IllegalStateException", "stackTrace")
        assertThat(problem.has("detail")).isFalse()
    }

    @Test
    fun `validation errors use escaped JSON pointers without rejected values`() {
        val response =
            mvc.perform(post("/validate").contentType(MediaType.APPLICATION_JSON).content("{}")).andReturn().response
        val problem = mapper.readTree(response.contentAsByteArray)
        val errors = problem.path("errors")

        assertThat(response.status).isEqualTo(400)
        assertThat(problem.path("code").stringValue()).isEqualTo("VALIDATION_FAILED")
        assertThat(errors.size()).isEqualTo(2)
        assertThat(errors.path(0).path("pointer").stringValue()).isEmpty()
        assertThat(errors.path(1).path("pointer").stringValue()).isEqualTo("/items/0/a~1b~0c")
        assertThat(errors.path(1).path("code").stringValue()).isEqualTo("INVALID_VALUE")
        assertThat(response.contentAsString).doesNotContain("private value", "private message")
    }

    @Test
    fun `preserves framework status and headers for unsupported methods and media types`() {
        val method = mvc.perform(get("/validate")).andReturn().response
        val media =
            mvc.perform(post("/validate").contentType(MediaType.TEXT_PLAIN).content("text")).andReturn().response

        assertThat(method.status).isEqualTo(405)
        assertThat(method.getHeader("Allow")).contains("POST")
        assertThat(media.status).isEqualTo(415)
        for (response in listOf(method, media)) {
            assertThat(response.contentType).startsWith("application/problem+json")
            assertThat(mapper.readTree(response.contentAsByteArray).path("code").stringValue())
                .isEqualTo("HTTP_CLIENT_ERROR")
        }
    }

    @RestController
    class TestController {
        @PostMapping("/validate", consumes = [MediaType.APPLICATION_JSON_VALUE])
        fun validate(
            @RequestBody body: String,
        ): String {
            val method = javaClass.getMethod("validate", String::class.java)
            val binding = BeanPropertyBindingResult(body, "input")
            binding.addError(ObjectError("input", "private message"))
            binding.addError(
                FieldError("input", "items[0].a/b~c", "private value", false, null, null, "private message"),
            )
            throw MethodArgumentNotValidException(MethodParameter(method, 0), binding)
        }
    }
}
