package com.github.teamjegl.common.web

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.boot.autoconfigure.AutoConfigurations
import org.springframework.boot.test.context.runner.ApplicationContextRunner
import org.springframework.boot.test.context.runner.WebApplicationContextRunner
import org.springframework.boot.webmvc.autoconfigure.DispatcherServletPath
import org.springframework.boot.webmvc.autoconfigure.error.ErrorMvcAutoConfiguration
import org.springframework.boot.webmvc.error.ErrorController
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

class ProblemDetailsAutoConfigurationTest {
    private val servletContext =
        WebApplicationContextRunner()
            .withUserConfiguration(DispatcherPathConfiguration::class.java)
            .withConfiguration(
                AutoConfigurations.of(
                    ProblemDetailsAutoConfiguration::class.java,
                    ErrorMvcAutoConfiguration::class.java,
                ),
            )

    @Test
    fun `backs off in a non servlet context`() {
        ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(ProblemDetailsAutoConfiguration::class.java))
            .run { assertThat(it).doesNotHaveBean(ProblemDetails::class.java) }
    }

    @Test
    fun `registers the platform beans and replaces the Boot error controller`() {
        servletContext.run {
            assertThat(it).hasSingleBean(ProblemDetails::class.java)
            assertThat(it).hasSingleBean(ProblemDetailsAdvice::class.java)
            assertThat(it).hasSingleBean(ProblemTraceFilter::class.java)
            assertThat(it).hasSingleBean(ErrorController::class.java)
            assertThat(it.getBean(ErrorController::class.java)).isInstanceOf(ProblemErrorController::class.java)
        }
    }

    @Test
    fun `preserves service supplied beans`() {
        servletContext.withUserConfiguration(CustomConfiguration::class.java).run {
            assertThat(it.getBean(ProblemDetails::class.java)).isSameAs(it.getBean("customProblems"))
            assertThat(it.getBean(ProblemTraceFilter::class.java)).isSameAs(it.getBean("customTraceFilter"))
            assertThat(it.getBean(ProblemDetailsAdvice::class.java)).isSameAs(it.getBean("customAdvice"))
            assertThat(it.getBean(ErrorController::class.java)).isSameAs(it.getBean("customErrorController"))
        }
    }

    @Configuration(proxyBeanMethods = false)
    class DispatcherPathConfiguration {
        @Bean
        fun dispatcherServletPath(): DispatcherServletPath = DispatcherServletPath { "/" }
    }

    @Configuration(proxyBeanMethods = false)
    class CustomConfiguration {
        @Bean
        fun customProblems(): ProblemDetails = ProblemDetails()

        @Bean
        fun customTraceFilter(): ProblemTraceFilter = ProblemTraceFilter()

        @Bean
        fun customAdvice(problems: ProblemDetails): ProblemDetailsAdvice = ProblemDetailsAdvice(problems)

        @Bean
        fun customErrorController(): ErrorController = object : ErrorController {}
    }
}
