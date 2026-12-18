package fr.iolabs.leaf.mcp;

import java.util.List;
import java.util.Locale;

final class McpCatalogFilter {

	private McpCatalogFilter() {
	}

	static boolean accessible(McpEndpoint endpoint, McpCaller caller) {
		if (caller == null) {
			return false;
		}
		if (caller.apiKey) {
			if (endpoint.scope == null || !caller.scopes.contains(endpoint.scope)) {
				return false;
			}
			if (endpoint.permitAll) {
				return true;
			}
		} else if (endpoint.permitAll) {
			return true;
		}
		if (endpoint.adminOnly && !caller.admin) {
			return false;
		}
		if (endpoint.mandatoryOrganization && !caller.organizationMember) {
			return false;
		}
		return true;
	}

	static void place(McpCatalog catalog, McpEndpoint endpoint) {
		boolean resource = "GET".equals(endpoint.method) || "HEAD".equals(endpoint.method);
		List<McpEntry> target = resource ? catalog.getResources() : catalog.getTools();
		String name = unique(target, endpoint.name, endpoint.method);
		target.add(new McpEntry(name, endpoint.description, endpoint.method, endpoint.path, endpoint.scope,
				endpoint.requestSchema, endpoint.responseSchema));
	}

	private static String unique(List<McpEntry> entries, String name, String method) {
		if (!taken(entries, name)) {
			return name;
		}
		String withMethod = name + "_" + method.toLowerCase(Locale.ROOT);
		if (!taken(entries, withMethod)) {
			return withMethod;
		}
		return withMethod + "_" + entries.size();
	}

	private static boolean taken(List<McpEntry> entries, String name) {
		for (McpEntry entry : entries) {
			if (name.equals(entry.getName())) {
				return true;
			}
		}
		return false;
	}
}
