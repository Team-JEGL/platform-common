package com.github.teamjegl.common.web

import jakarta.servlet.RequestDispatcher
import jakarta.servlet.http.HttpServletRequest
import org.springframework.boot.webmvc.error.ErrorController
import org.springframework.http.HttpStatus
import org.springframework.http.HttpStatusCode
import org.springframework.http.MediaType
import org.springframework.http.ProblemDetail
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("\${spring.web.error.path:\${error.path:/error}}")
class ProblemErrorController(
    private val problems: ProblemDetails,
) : ErrorController {
    @RequestMapping
    fun error(request: HttpServletRequest): ResponseEntity<ProblemDetail> {
        val original = request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE) as? Int
        val status =
            when {
                original == null -> HttpStatus.NOT_FOUND
                original in problemStatusRange -> HttpStatusCode.valueOf(original)
                else -> HttpStatus.INTERNAL_SERVER_ERROR
            }
        return ResponseEntity
            .status(status)
            .contentType(MediaType.APPLICATION_PROBLEM_JSON)
            .body(problems.forStatus(status, request))
    }
}
