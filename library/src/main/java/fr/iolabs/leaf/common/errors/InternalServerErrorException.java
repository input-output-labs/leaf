package fr.iolabs.leaf.common.errors;

public class InternalServerErrorException extends WebException {
	private static final long serialVersionUID = 1L;

	private final String technicalMessage;

	public InternalServerErrorException() {
		this(null);
	}

	public InternalServerErrorException(String message) {
		super(500, "Internal Server Error");
		this.technicalMessage = message;
	}

	public String getTechnicalMessage() {
		return technicalMessage;
	}
}
