package fr.iolabs.leaf.mcp;

import java.util.Map;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class McpEntry {

	private final String name;
	private final String description;
	private final String method;
	private final String path;
	private final String scope;
	private final Map<String, Object> requestSchema;
	private final Map<String, Object> responseSchema;

	public McpEntry(String name, String description, String method, String path, String scope,
			Map<String, Object> requestSchema, Map<String, Object> responseSchema) {
		this.name = name;
		this.description = description;
		this.method = method;
		this.path = path;
		this.scope = scope;
		this.requestSchema = requestSchema;
		this.responseSchema = responseSchema;
	}

	public String getName() {
		return name;
	}

	public String getDescription() {
		return description;
	}

	public String getMethod() {
		return method;
	}

	public String getPath() {
		return path;
	}

	public String getScope() {
		return scope;
	}

	public Map<String, Object> getRequestSchema() {
		return requestSchema;
	}

	public Map<String, Object> getResponseSchema() {
		return responseSchema;
	}
}
