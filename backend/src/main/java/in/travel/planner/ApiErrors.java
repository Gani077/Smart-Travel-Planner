package in.travel.planner;

import java.util.*;
import org.slf4j.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.ErrorResponse;

@RestControllerAdvice
class ApiErrors {
    static final Logger log = LoggerFactory.getLogger(ApiErrors.class);
    record ErrorBody(String message, Map<String, String> fields) {}

    private ResponseEntity<ErrorBody> error(int code, String message, Map<String, String> fields) {
        log.warn("Rejected request status={} fields={}", code, fields.keySet());
        return ResponseEntity.status(code).body(new ErrorBody(message, fields));
    }

    @ExceptionHandler(Problem.class)
    ResponseEntity<ErrorBody> handle(Problem e) {
        return error(e.status, e.getMessage(), e.field == null ? Map.of() : Map.of(e.field, e.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ErrorBody> validation(MethodArgumentNotValidException e) {
        var fields = new LinkedHashMap<String,String>();
        for (var issue : e.getBindingResult().getFieldErrors()) {
            String field = issue.getField().split("\\[")[0];
            fields.putIfAbsent(field, issue.getDefaultMessage());
        }
        return error(400, "Check the highlighted details.", fields);
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    ResponseEntity<ErrorBody> unreadable() {
        return error(400, "Check the dates, amounts and field names.", Map.of());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<ErrorBody> conflict() {
        return error(409, "This record already exists or is still in use.", Map.of());
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ErrorBody> unexpected(Exception e) {
        if (e instanceof ErrorResponse web) return error(web.getStatusCode().value(), "Request unavailable.", Map.of());
        log.error("Unexpected failure type={}", e.getClass().getSimpleName());
        return ResponseEntity.internalServerError().body(new ErrorBody("Unable to complete the request.", Map.of()));
    }
}
