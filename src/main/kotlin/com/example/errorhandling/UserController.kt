package com.example.errorhandling

import jakarta.validation.Valid
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import org.springframework.http.HttpStatusCode
import org.springframework.http.ResponseEntity
import org.springframework.validation.annotation.Validated
import org.springframework.web.ErrorResponseException
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/users")
class UserController {
    @PostMapping
    fun create(@RequestBody @Valid user: User) : ResponseEntity<Void>{
        if(user.name == "xxx") {
            throw UserCreationFailedException()
        } else if (user.name == "yyy") {
            throw ErrorResponseException(HttpStatusCode.valueOf(403))
        }
        return ResponseEntity(HttpStatusCode.valueOf(201))
    }

    @GetMapping
    @Validated
    fun find(@NotBlank @RequestParam name:String?) : User {
        if(name == "xxx") {
            throw UserNotFoundException()
        } else if (name == "yyy") {
            throw ErrorResponseException(HttpStatusCode.valueOf(451))
        }
        return User(name)
    }
}

data class User(@field:NotBlank val name:String?)

class UserCreationFailedException : RuntimeException()

class UserNotFoundException : ErrorResponseException(HttpStatusCode.valueOf(404))