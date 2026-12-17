package fr.iolabs.leaf.common.errors;

public class ForbiddenException extends WebException {

	private static final long serialVersionUID = 1L;

	public ForbiddenException() {
		this("");
	}

	public ForbiddenException(String message) {
		super(403, "Forbidden" + (message != null ? " - " + message : ""));
	}
}
