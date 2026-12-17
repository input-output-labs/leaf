package fr.iolabs.leaf.common.errors;

import java.util.List;
import java.util.Locale;

import org.springframework.http.HttpStatus;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class ProblemDetail {

	public static final String TYPE_BASE = "https://io-labs.fr/leaf/problems/";

	private String type;
	private String title;
	private int status;
	private String detail;
	private String instance;
	private String code;
	private List<ProblemFieldError> errors;

	public static ProblemDetail fromWebException(WebException exception, String instance) {
		String detail = exception.getName();
		ProblemDetail problem = build(exception.getCode(), titleOf(detail), detail, instance, exception.getProblemCode());
		if (exception instanceof ValidationException) {
			problem.setErrors(((ValidationException) exception).getErrors());
		}
		return problem;
	}

	public static ProblemDetail forHttpStatus(HttpStatus status, String instance) {
		String title = status.getReasonPhrase();
		return build(status.value(), title, title, instance);
	}

	public static ProblemDetail unexpected(String instance) {
		return forHttpStatus(HttpStatus.INTERNAL_SERVER_ERROR, instance);
	}

	private static ProblemDetail build(int status, String title, String detail, String instance) {
		return build(status, title, detail, instance, null);
	}

	private static ProblemDetail build(int status, String title, String detail, String instance, String problemCode) {
		String code = problemCode != null ? problemCode : ProblemCodes.forStatus(status);
		ProblemDetail problem = new ProblemDetail();
		problem.type = TYPE_BASE + code.toLowerCase(Locale.ROOT).replace('_', '-');
		problem.title = title;
		problem.status = status;
		problem.detail = detail;
		problem.instance = instance;
		problem.code = code;
		return problem;
	}

	private static String titleOf(String detail) {
		if (detail == null) {
			return "";
		}
		int split = detail.indexOf(" - ");
		if (split > 0) {
			return detail.substring(0, split);
		}
		return detail;
	}

	public String getType() {
		return type;
	}

	public String getTitle() {
		return title;
	}

	public int getStatus() {
		return status;
	}

	public String getDetail() {
		return detail;
	}

	public String getInstance() {
		return instance;
	}

	public String getCode() {
		return code;
	}

	public List<ProblemFieldError> getErrors() {
		return errors;
	}

	public void setErrors(List<ProblemFieldError> errors) {
		this.errors = errors;
	}
}
