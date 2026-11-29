package com.github.teamjegl.common.web

import org.springframework.boot.autoconfigure.AutoConfiguration
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication
import org.springframework.boot.webmvc.autoconfigure.error.ErrorMvcAutoConfiguration
import org.springframework.boot.webmvc.error.ErrorController
import org.springframework.context.annotation.Bean
import org.springframework.web.servlet.DispatcherServlet

@AutoConfiguration(before = [ErrorMvcAutoConfiguration::class])
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@ConditionalOnClass(DispatcherServlet::class)
class ProblemDetailsAutoConfiguration {
    @Bean
    @ConditionalOnMissingBean
    fun problemDetails(): ProblemDetails = ProblemDetails()

    @Bean
    @ConditionalOnMissingBean
    fun problemTraceFilter(): ProblemTraceFilter = ProblemTraceFilter()

    @Bean
    @ConditionalOnMissingBean
    fun problemDetailsAdvice(problems: ProblemDetails): ProblemDetailsAdvice = ProblemDetailsAdvice(problems)

    @Bean
    @ConditionalOnMissingBean(ErrorController::class)
    fun problemErrorController(problems: ProblemDetails): ProblemErrorController = ProblemErrorController(problems)
}
