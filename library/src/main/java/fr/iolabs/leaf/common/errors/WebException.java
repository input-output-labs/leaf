package fr.iolabs.leaf.common.errors;

public class WebException extends RuntimeException {
	private static final long serialVersionUID = 6295151762267787645L;

	private final int code;
	private final String name;
	private final String problemCode;
	
	protected WebException(int code, String name) {
		this(code, name, null);
	}

	protected WebException(int code, String name, String problemCode) {
		this.code = code;
		this.name = name;
		this.problemCode = problemCode;
	}

	public int getCode() {
		return code;
	}

	public String getName() {
		return name;
	}

	public String getProblemCode() {
		return problemCode;
	}
}
