package fr.iolabs.leaf.common.errors;

public class OperationNotAllowedException extends WebException {

	private static final long serialVersionUID = 1L;

	public OperationNotAllowedException(String message) {
		super(403, "Operation not allowed" + (message != null ? " - " + message : ""),
				ProblemCodes.OPERATION_NOT_ALLOWED);
	}
}
