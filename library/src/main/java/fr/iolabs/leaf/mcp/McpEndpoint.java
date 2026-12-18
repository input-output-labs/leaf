package fr.iolabs.leaf.mcp;

import java.util.Map;

final class McpEndpoint {

	final String name;
	final String description;
	final String method;
	final String path;
	final String scope;
	final boolean adminOnly;
	final boolean permitAll;
	final boolean mandatoryOrganization;
	final String[] eligibilities;
	final Map<String, Object> requestSchema;
	final Map<String, Object> responseSchema;

	McpEndpoint(String name, String description, String method, String path, String scope, boolean adminOnly,
			boolean permitAll, boolean mandatoryOrganization, String[] eligibilities,
			Map<String, Object> requestSchema, Map<String, Object> responseSchema) {
		this.name = name;
		this.description = description;
		this.method = method;
		this.path = path;
		this.scope = scope;
		this.adminOnly = adminOnly;
		this.permitAll = permitAll;
		this.mandatoryOrganization = mandatoryOrganization;
		this.eligibilities = eligibilities == null ? new String[0] : eligibilities;
		this.requestSchema = requestSchema;
		this.responseSchema = responseSchema;
	}
}
