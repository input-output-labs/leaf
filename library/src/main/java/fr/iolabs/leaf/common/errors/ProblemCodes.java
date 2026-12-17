package fr.iolabs.leaf.common.errors;

public final class ProblemCodes {

	public static final String INVALID_REQUEST = "INVALID_REQUEST";
	public static final String UNAUTHORIZED = "UNAUTHORIZED";
	public static final String INSUFFICIENT_PERMISSIONS = "INSUFFICIENT_PERMISSIONS";
	public static final String RESOURCE_NOT_FOUND = "RESOURCE_NOT_FOUND";
	public static final String METHOD_NOT_ALLOWED = "METHOD_NOT_ALLOWED";
	public static final String UNSUPPORTED_MEDIA_TYPE = "UNSUPPORTED_MEDIA_TYPE";
	public static final String INVALID_STATE_TRANSITION = "INVALID_STATE_TRANSITION";
	public static final String RESOURCE_ALREADY_EXISTS = "RESOURCE_ALREADY_EXISTS";
	public static final String OPERATION_NOT_ALLOWED = "OPERATION_NOT_ALLOWED";
	public static final String VALIDATION_ERROR = "VALIDATION_ERROR";
	public static final String INTERNAL_ERROR = "INTERNAL_ERROR";

	private ProblemCodes() {
	}

	public static String forStatus(int status) {
		switch (status) {
		case 400:
			return INVALID_REQUEST;
		case 401:
			return UNAUTHORIZED;
		case 403:
			return INSUFFICIENT_PERMISSIONS;
		case 404:
			return RESOURCE_NOT_FOUND;
		case 405:
			return METHOD_NOT_ALLOWED;
		case 415:
			return UNSUPPORTED_MEDIA_TYPE;
		case 409:
			return INVALID_STATE_TRANSITION;
		case 422:
			return VALIDATION_ERROR;
		case 500:
			return INTERNAL_ERROR;
		default:
			return "HTTP_" + status;
		}
	}
}
