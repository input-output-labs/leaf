package fr.iolabs.leaf.common.errors;

public class ConflictException extends WebException {

	private static final long serialVersionUID = 1L;

	public ConflictException(String message) {
		super(409, "Invalid resource state" + (message != null ? " - " + message : ""));
	}
}
