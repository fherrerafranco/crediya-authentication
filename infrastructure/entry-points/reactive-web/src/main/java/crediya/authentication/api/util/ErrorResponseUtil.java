package crediya.authentication.api.util;

import crediya.authentication.model.exception.AuthenticationException;
import crediya.authentication.model.exception.AuthorizationException;
import crediya.authentication.model.exception.BusinessRuleViolationException;
import crediya.authentication.model.exception.ValidationException;
import lombok.experimental.UtilityClass;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.server.ServerResponse;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@UtilityClass
public class ErrorResponseUtil {

    public static Mono<ServerResponse> handleDomainException(Throwable error) {
        if (error instanceof ValidationException) {
            return createErrorResponse(HttpStatus.BAD_REQUEST, "Bad Request", error.getMessage());
        }

        if (error instanceof BusinessRuleViolationException) {
            return createErrorResponse(HttpStatus.CONFLICT, "Conflict", error.getMessage());
        }

        if (error instanceof AuthenticationException) {
            return createErrorResponse(HttpStatus.UNAUTHORIZED, "Unauthorized", error.getMessage());
        }

        if (error instanceof AuthorizationException) {
            return createErrorResponse(HttpStatus.FORBIDDEN, "Forbidden", error.getMessage());
        }

        // Generic server error for unexpected exceptions
        return createErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR, "Internal Server Error",
                "Service temporarily unavailable");
    }

    private static Mono<ServerResponse> createErrorResponse(HttpStatus status, String error, String message) {
        Map<String, Object> errorResponse = new HashMap<>();
        errorResponse.put("timestamp", LocalDateTime.now());
        errorResponse.put("status", status.value());
        errorResponse.put("error", error);
        errorResponse.put("message", message);

        return ServerResponse.status(status)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(errorResponse);
    }
}