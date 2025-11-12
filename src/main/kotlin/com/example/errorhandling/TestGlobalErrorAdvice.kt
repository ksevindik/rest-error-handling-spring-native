package com.example.errorhandling

import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatusCode
import org.springframework.http.ProblemDetail
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.context.request.WebRequest
import org.springframework.web.method.annotation.HandlerMethodValidationException
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler
import java.lang.Exception

@RestControllerAdvice
class TestGlobalErrorAdvice : ResponseEntityExceptionHandler() {
    override fun handleExceptionInternal(
        ex: Exception,
        body: Any?,
        headers: HttpHeaders,
        statusCode: HttpStatusCode,
        request: WebRequest
    ): ResponseEntity<in Any>? {
        if(ex is MethodArgumentNotValidException || ex is HandlerMethodValidationException) {
            var pd : ProblemDetail? = null
            if(ex is MethodArgumentNotValidException) {
                pd = ex.body
            } else if (ex is HandlerMethodValidationException){
                pd = ex.body
            }
            val validationErrors = mutableMapOf<String, String>()
            if (ex is MethodArgumentNotValidException) {
                ex.bindingResult.fieldErrors.forEach {
                    validationErrors[it.field] = it.defaultMessage!!
                }
            } else if (ex is HandlerMethodValidationException) {
                ex.parameterValidationResults.forEach { validationResult ->
                    validationResult.resolvableErrors.forEach { error ->
                        validationErrors[validationResult.methodParameter.parameterName
                            ?: validationResult.methodParameter.parameterIndex.toString()] = error.defaultMessage!!
                    }
                }
            }
            pd!!.setProperty("validationErrors", validationErrors)
        }
        return super.handleExceptionInternal(ex, body, headers, statusCode, request)
    }
}