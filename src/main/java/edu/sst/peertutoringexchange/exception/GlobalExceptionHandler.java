package edu.sst.peertutoringexchange.exception;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonMappingException;
import edu.sst.peertutoringexchange.dto.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.ErrorResponseException;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * Turns every exception raised while handling an API request into an {@link ErrorResponse}:
 * {@code {"status", "message", "path", "errors"}}. {@code errors} maps field or parameter names
 * to messages and is {@code {}} when the error is not about a specific field.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(TutorProfileNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleTutorProfileNotFound(TutorProfileNotFoundException ex,
                                                                    HttpServletRequest request) {
        return build(HttpStatus.NOT_FOUND, ex.getMessage(), request, Map.of());
    }

    @ExceptionHandler(TutoringOfferNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleTutoringOfferNotFound(TutoringOfferNotFoundException ex,
                                                                     HttpServletRequest request) {
        return build(HttpStatus.NOT_FOUND, ex.getMessage(), request, Map.of());
    }

    @ExceptionHandler(DuplicateTutorProfileEmailException.class)
    public ResponseEntity<ErrorResponse> handleDuplicateTutorProfileEmail(DuplicateTutorProfileEmailException ex,
                                                                          HttpServletRequest request) {
        return build(HttpStatus.CONFLICT, ex.getMessage(), request, Map.of("email", "is already used by another profile"));
    }

    @ExceptionHandler(InvalidRequestException.class)
    public ResponseEntity<ErrorResponse> handleInvalidRequest(InvalidRequestException ex, HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, ex.getMessage(), request, ex.getErrors());
    }

    /** {@code @Valid @RequestBody} failures on endpoints without other constrained parameters (POST). */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleBodyValidation(MethodArgumentNotValidException ex,
                                                              HttpServletRequest request) {
        List<String[]> errors = new ArrayList<>();
        addBindingErrors(errors, ex.getBindingResult().getFieldErrors(), ex.getBindingResult().getGlobalErrors());
        return build(HttpStatus.BAD_REQUEST, "Validation failed", request, collect(errors));
    }

    /**
     * Constraint failures on path variables and query parameters. When a method has constrained parameters,
     * Spring validates its {@code @Valid} body in the same step, so body field errors can arrive here too.
     */
    @ExceptionHandler({ConstraintViolationException.class, HandlerMethodValidationException.class})
    public ResponseEntity<ErrorResponse> handleParameterValidation(Exception ex, HttpServletRequest request) {
        List<String[]> errors = new ArrayList<>();
        if (ex instanceof HandlerMethodValidationException methodEx) {
            for (ParameterValidationResult result : methodEx.getParameterValidationResults()) {
                if (result instanceof ParameterErrors parameterErrors) {
                    addBindingErrors(errors, parameterErrors.getFieldErrors(), parameterErrors.getGlobalErrors());
                } else {
                    String name = parameterName(result.getMethodParameter());
                    result.getResolvableErrors().forEach(error -> errors.add(new String[]{name, error.getDefaultMessage()}));
                }
            }
        } else if (ex instanceof ConstraintViolationException violationEx) {
            for (ConstraintViolation<?> violation : violationEx.getConstraintViolations()) {
                errors.add(new String[]{lastNodeName(violation.getPropertyPath()), violation.getMessage()});
            }
        }
        return build(HttpStatus.BAD_REQUEST, "Validation failed", request, collect(errors));
    }

    /** Unreadable or malformed body, a parameter of the wrong type, or a missing required parameter. */
    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class})
    public ResponseEntity<ErrorResponse> handleMalformedRequest(Exception ex, HttpServletRequest request) {
        if (ex instanceof MethodArgumentTypeMismatchException mismatch) {
            String type = mismatch.getRequiredType() == null ? "value" : mismatch.getRequiredType().getSimpleName();
            return build(HttpStatus.BAD_REQUEST, "Invalid value for parameter '" + mismatch.getName() + "'", request,
                    Map.of(mismatch.getName(), "must be a valid " + type));
        }
        if (ex instanceof MissingServletRequestParameterException missing) {
            return build(HttpStatus.BAD_REQUEST, "Missing required parameter '" + missing.getParameterName() + "'",
                    request, Map.of(missing.getParameterName(), "is required"));
        }
        String detail = String.valueOf(ex.getMessage());
        if (detail.startsWith("Required request body is missing")) {
            return build(HttpStatus.BAD_REQUEST, "Request body is missing", request, Map.of());
        }
        Throwable cause = ex.getCause();
        if (cause instanceof JsonMappingException mapping && !(cause instanceof com.fasterxml.jackson.core.JsonParseException)) {
            String field = jsonPath(mapping);
            if (!field.isEmpty()) {
                return build(HttpStatus.BAD_REQUEST, "Malformed request body", request,
                        Map.of(field, "has an invalid type or value"));
            }
        }
        if (cause instanceof JsonProcessingException) {
            return build(HttpStatus.BAD_REQUEST, "Malformed JSON request body", request, Map.of());
        }
        return build(HttpStatus.BAD_REQUEST, "Malformed request body", request, Map.of());
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleMethodNotAllowed(HttpRequestMethodNotSupportedException ex,
                                                                HttpServletRequest request) {
        return buildFramework(ex.getStatusCode(), ex.getHeaders(),
                "Method " + ex.getMethod() + " is not supported for this path", request);
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleUnsupportedMediaType(HttpMediaTypeNotSupportedException ex,
                                                                    HttpServletRequest request) {
        return buildFramework(ex.getStatusCode(), ex.getHeaders(),
                "Content type " + ex.getContentType() + " is not supported; use application/json", request);
    }

    @ExceptionHandler(HttpMediaTypeNotAcceptableException.class)
    public ResponseEntity<ErrorResponse> handleNotAcceptable(HttpMediaTypeNotAcceptableException ex,
                                                             HttpServletRequest request) {
        return buildFramework(ex.getStatusCode(), ex.getHeaders(), "Requested media type is not acceptable", request);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponse> handleNoResourceFound(NoResourceFoundException ex,
                                                               HttpServletRequest request) {
        return buildFramework(ex.getStatusCode(), ex.getHeaders(), "No endpoint " + request.getMethod() + " "
                + request.getRequestURI(), request);
    }

    /** Other framework errors that carry their own HTTP status. */
    @ExceptionHandler(ErrorResponseException.class)
    public ResponseEntity<ErrorResponse> handleErrorResponseException(ErrorResponseException ex,
                                                                      HttpServletRequest request) {
        String message = ex.getBody().getDetail() != null ? ex.getBody().getDetail() : ex.getBody().getTitle();
        return buildFramework(ex.getStatusCode(), ex.getHeaders(), message, request);
    }

    /** Anything unexpected: logged with its cause, answered with a safe 500 that reveals no internals. */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> catchAll(Exception ex, HttpServletRequest request) {
        log.error("Unexpected error handling {} {}", request.getMethod(), request.getRequestURI(), ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "Internal server error", request, Map.of());
    }

    private static ResponseEntity<ErrorResponse> build(HttpStatusCode status, String message,
                                                       HttpServletRequest request, Map<String, String> errors) {
        return ResponseEntity.status(status)
                .body(new ErrorResponse(status.value(), message, request.getRequestURI(), new TreeMap<>(errors)));
    }

    private static ResponseEntity<ErrorResponse> buildFramework(HttpStatusCode status, HttpHeaders headers,
                                                                String message, HttpServletRequest request) {
        return ResponseEntity.status(status)
                .headers(headers)
                .body(new ErrorResponse(status.value(), message, request.getRequestURI(), Map.of()));
    }

    private static void addBindingErrors(List<String[]> errors, List<FieldError> fieldErrors,
                                         List<ObjectError> globalErrors) {
        fieldErrors.forEach(error -> errors.add(new String[]{error.getField(), error.getDefaultMessage()}));
        globalErrors.forEach(error -> errors.add(new String[]{error.getObjectName(), error.getDefaultMessage()}));
    }

    /** Groups messages by field; a field with several failed rules gets them joined in a stable order. */
    private static Map<String, String> collect(List<String[]> errors) {
        return errors.stream().collect(Collectors.groupingBy(
                error -> error[0],
                TreeMap::new,
                Collectors.collectingAndThen(
                        Collectors.mapping(error -> error[1], Collectors.toCollection(TreeSet::new)),
                        messages -> String.join("; ", messages))));
    }

    private static String parameterName(MethodParameter parameter) {
        PathVariable pathVariable = parameter.getParameterAnnotation(PathVariable.class);
        if (pathVariable != null && !pathVariable.name().isEmpty()) {
            return pathVariable.name();
        }
        RequestParam requestParam = parameter.getParameterAnnotation(RequestParam.class);
        if (requestParam != null && !requestParam.name().isEmpty()) {
            return requestParam.name();
        }
        String name = parameter.getParameterName();
        return name != null ? name : "arg" + parameter.getParameterIndex();
    }

    private static String lastNodeName(Path path) {
        String name = null;
        for (Path.Node node : path) {
            name = node.getName();
        }
        return name != null ? name : path.toString();
    }

    /** JSON location of a type problem, e.g. {@code ownerId} or {@code tags[1]}. */
    private static String jsonPath(JsonMappingException ex) {
        StringBuilder path = new StringBuilder();
        for (JsonMappingException.Reference reference : ex.getPath()) {
            if (reference.getFieldName() != null) {
                if (!path.isEmpty()) {
                    path.append('.');
                }
                path.append(reference.getFieldName());
            } else if (reference.getIndex() >= 0) {
                path.append('[').append(reference.getIndex()).append(']');
            }
        }
        return path.toString();
    }
}
