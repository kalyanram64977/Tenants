package com.household.common;
import org.springframework.http.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.Map;
@RestControllerAdvice
public class ApiExceptionHandler {
 @ExceptionHandler(IllegalArgumentException.class)
 public ResponseEntity<Map<String,String>> badRequest(IllegalArgumentException ex){return ResponseEntity.badRequest().body(Map.of("error",ex.getMessage()));}
 @ExceptionHandler(IllegalStateException.class)
 public ResponseEntity<Map<String,String>> configuration(IllegalStateException ex){return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("error",ex.getMessage()));}
 @ExceptionHandler(MethodArgumentNotValidException.class)
 public ResponseEntity<Map<String,String>> validation(MethodArgumentNotValidException ex){String message=ex.getBindingResult().getFieldErrors().stream().findFirst().map(e->e.getDefaultMessage()).orElse("Invalid request");return ResponseEntity.badRequest().body(Map.of("error",message));}
 @ExceptionHandler(ResponseStatusException.class)
 public ResponseEntity<Map<String,String>> responseStatus(ResponseStatusException ex){String message=ex.getReason()!=null?ex.getReason():"Request failed";return ResponseEntity.status(ex.getStatusCode()).body(Map.of("error",message));}
}
