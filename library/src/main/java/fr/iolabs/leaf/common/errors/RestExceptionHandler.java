package fr.iolabs.leaf.common.errors;

import java.nio.charset.StandardCharsets;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@Order(Ordered.HIGHEST_PRECEDENCE)
@ControllerAdvice
public class RestExceptionHandler extends ResponseEntityExceptionHandler {

	static final MediaType PROBLEM_JSON = new MediaType("application", "problem+json", StandardCharsets.UTF_8);

	private static final Logger LOGGER = LoggerFactory.getLogger(RestExceptionHandler.class);

	@ExceptionHandler(WebException.class)
	protected ResponseEntity<Object> handleWebException(WebException exception, WebRequest request) {
		String instance = instanceOf(request);
		if (exception instanceof InternalServerErrorException) {
			LOGGER.error("Internal server error on {}: {}", instance,
					((InternalServerErrorException) exception).getTechnicalMessage());
		}
		return respond(ProblemDetail.fromWebException(exception, instance));
	}

	@ExceptionHandler(Exception.class)
	protected ResponseEntity<Object> handleUnexpected(Exception exception, WebRequest request) {
		String instance = instanceOf(request);
		LOGGER.error("Unhandled API exception on {}", instance, exception);
		return respond(ProblemDetail.unexpected(instance));
	}

	@Override
	protected ResponseEntity<Object> handleExceptionInternal(Exception exception, Object body, HttpHeaders headers,
			HttpStatus status, WebRequest request) {
		HttpStatus resolved = status == null ? HttpStatus.INTERNAL_SERVER_ERROR : status;
		String instance = instanceOf(request);
		if (resolved.is5xxServerError()) {
			LOGGER.error("Spring MVC exception on {}", instance, exception);
		} else {
			LOGGER.warn("Rejected request on {}: {}", instance, exception.toString());
		}
		HttpHeaders responseHeaders = new HttpHeaders();
		responseHeaders.setContentType(PROBLEM_JSON);
		if (headers != null && headers.getFirst(HttpHeaders.ALLOW) != null) {
			responseHeaders.set(HttpHeaders.ALLOW, headers.getFirst(HttpHeaders.ALLOW));
		}
		return new ResponseEntity<>(ProblemDetail.forHttpStatus(resolved, instance), responseHeaders, resolved);
	}

	private ResponseEntity<Object> respond(ProblemDetail problem) {
		return ResponseEntity.status(problem.getStatus()).contentType(PROBLEM_JSON).body(problem);
	}

	private static String instanceOf(WebRequest request) {
		if (request instanceof ServletWebRequest) {
			return ((ServletWebRequest) request).getRequest().getRequestURI();
		}
		return null;
	}
}
