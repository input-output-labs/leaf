package fr.iolabs.leaf.common.errors;

import java.util.List;

public class ValidationException extends WebException {

	private static final long serialVersionUID = 1L;

	private final List<ProblemFieldError> errors;

	public ValidationException(List<ProblemFieldError> errors) {
		super(422, "Validation failed");
		this.errors = errors == null ? List.of() : List.copyOf(errors);
	}

	public List<ProblemFieldError> getErrors() {
		return errors;
	}
}
