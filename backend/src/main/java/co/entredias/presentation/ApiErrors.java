package co.entredias.presentation;

import co.entredias.domain.Failure;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
class ApiErrors extends ResponseEntityExceptionHandler {
  private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger(ApiErrors.class);

  @ExceptionHandler(Exception.class)
  ProblemDetail unexpected(Exception exception) {
    LOG.error("Unexpected API failure ({})", exception.getClass().getName());
    var problem = ProblemDetail.forStatus(HttpStatus.INTERNAL_SERVER_ERROR);
    problem.setProperty("code", "INTERNAL_ERROR");
    return problem;
  }

  @ExceptionHandler(Failure.class)
  ProblemDetail failure(Failure failure) {
    int status =
        switch (failure.reason()) {
          case INVALID_INPUT -> 422;
          case UNAUTHENTICATED -> 401;
          case FORBIDDEN -> 403;
          case NOT_FOUND -> 404;
          case CONFLICT -> 409;
          case TOO_LARGE -> 413;
          case UNSUPPORTED_MEDIA -> 415;
          case RATE_LIMITED -> 429;
          case AUDIO_PROCESSING_BUSY, AUDIO_PROCESSING_UNAVAILABLE, STORAGE_UNAVAILABLE -> 503;
          case AUDIO_PROCESSING_TIMEOUT, AUDIO_PROCESSING_FAILED -> 422;
        };
    var problem = ProblemDetail.forStatus(status);
    problem.setProperty("code", failure.reason().name());
    return problem;
  }

  @Override
  protected ResponseEntity<Object> handleExceptionInternal(
      Exception ex, Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
    var problem = ProblemDetail.forStatus(status);
    problem.setProperty("code", "HTTP_" + status.value());
    return super.handleExceptionInternal(ex, problem, headers, status, request);
  }
}
