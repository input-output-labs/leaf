package fr.iolabs.leaf.common.errors;

public class AlreadyExistsException extends WebException {

	private static final long serialVersionUID = 1L;

	public AlreadyExistsException(String message) {
		super(409, "Resource already exists" + (message != null ? " - " + message : ""),
				ProblemCodes.RESOURCE_ALREADY_EXISTS);
	}
}
