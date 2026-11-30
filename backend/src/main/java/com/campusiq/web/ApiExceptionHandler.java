package com.campusiq.web;

import java.util.Map;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

@RestControllerAdvice
public class ApiExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);
    @ExceptionHandler(ResponseStatusException.class)
    ProblemDetail status(ResponseStatusException e) { return ProblemDetail.forStatusAndDetail(e.getStatusCode(), e.getReason()==null ? "Request failed" : e.getReason()); }
    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail validation(MethodArgumentNotValidException e) {
        var p = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,"Please correct the highlighted input.");
        p.setProperty("errors",e.getBindingResult().getFieldErrors().stream().collect(Collectors.toMap(
            x->x.getField(),x->x.getDefaultMessage()==null?"Invalid value":x.getDefaultMessage(),(a,b)->a)));
        return p;
    }
    @ExceptionHandler({HttpMessageNotReadableException.class, org.springframework.web.method.annotation.MethodArgumentTypeMismatchException.class})
    ProblemDetail malformed(Exception e) { return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,"Malformed request or unsupported value."); }
    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail conflict(Exception e) { return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,"A unique value already exists, or related academic data prevents deletion."); }
    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    ProblemDetail stale(Exception e) { return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,"This record changed. Refresh and try again."); }
    @ExceptionHandler(AccessDeniedException.class)
    ProblemDetail forbidden(Exception e) { return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN,"You do not have access to this resource."); }
    @ExceptionHandler(AuthenticationException.class)
    ProblemDetail unauthorized(Exception e) { return ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED,"Invalid email or password."); }
    @ExceptionHandler(org.springframework.web.servlet.resource.NoResourceFoundException.class)
    ProblemDetail missing(Exception e) { return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND,"Resource not found."); }
    @ExceptionHandler(org.springframework.web.HttpRequestMethodNotSupportedException.class)
    ProblemDetail method(Exception e) { return ProblemDetail.forStatusAndDetail(HttpStatus.METHOD_NOT_ALLOWED,"HTTP method is not supported for this resource."); }
    @ExceptionHandler(Exception.class)
    ProblemDetail unexpected(Exception e) {
        log.error("Unhandled request failure: {}",e.getClass().getName());
        return ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR,"An unexpected error occurred. Contact the administrator.");
    }
}
