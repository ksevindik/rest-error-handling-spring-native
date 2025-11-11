package com.example.errorhandling

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication
class RestErrorHandlingSpringNativeApplication

fun main(args: Array<String>) {
	runApplication<RestErrorHandlingSpringNativeApplication>(*args)
}
