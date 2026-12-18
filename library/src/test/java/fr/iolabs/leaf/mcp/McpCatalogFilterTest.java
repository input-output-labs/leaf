package fr.iolabs.leaf.mcp;

import java.util.Set;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class McpCatalogFilterTest {

	@Test
	void apiKeyKeepsOnlyMatchingScopes() {
		McpCaller key = caller(true, false, false, Set.of("account:read"));

		assertThat(McpCatalogFilter.accessible(endpoint("GET", "account:read", false, false, false), key)).isTrue();
		assertThat(McpCatalogFilter.accessible(endpoint("GET", "account:write", false, false, false), key)).isFalse();
		assertThat(McpCatalogFilter.accessible(endpoint("GET", null, false, false, false), key)).isFalse();
	}

	@Test
	void sessionSkipsScopeAndHonorsAdminAndOrganization() {
		McpCaller user = caller(false, false, false, Set.of());
		McpCaller admin = caller(false, true, true, Set.of());

		assertThat(McpCatalogFilter.accessible(endpoint("GET", "account:read", false, false, false), user)).isTrue();
		assertThat(McpCatalogFilter.accessible(endpoint("GET", "admin:account:read", true, false, false), user)).isFalse();
		assertThat(McpCatalogFilter.accessible(endpoint("GET", "admin:account:read", true, false, false), admin)).isTrue();
		assertThat(McpCatalogFilter.accessible(endpoint("GET", "org:read", false, false, true), user)).isFalse();
		assertThat(McpCatalogFilter.accessible(endpoint("GET", "org:read", false, false, true), admin)).isTrue();
	}

	@Test
	void permitAllBypassesAdminExceptForAnApiKeyWithoutTheScope() {
		McpCaller user = caller(false, false, false, Set.of());
		McpCaller key = caller(true, false, false, Set.of("public:read"));
		McpEndpoint open = endpoint("GET", null, true, true, true);
		McpEndpoint scopedOpen = endpoint("GET", "public:read", true, true, true);

		assertThat(McpCatalogFilter.accessible(open, user)).isTrue();
		assertThat(McpCatalogFilter.accessible(open, key)).isFalse();
		assertThat(McpCatalogFilter.accessible(scopedOpen, key)).isTrue();
	}

	@Test
	void placesReadsInResourcesAndWritesInTools() {
		McpCatalog catalog = new McpCatalog();
		McpCatalogFilter.place(catalog, endpoint("GET", "account:read", false, false, false));
		McpCatalogFilter.place(catalog, endpoint("POST", "account:write", false, false, false));
		McpCatalogFilter.place(catalog, endpoint("GET", "account:read", false, false, false));

		assertThat(catalog.getResources()).extracting(McpEntry::getName).containsExactly("account.me", "account.me_get");
		assertThat(catalog.getTools()).extracting(McpEntry::getMethod).containsExactly("POST");
	}

	private static McpCaller caller(boolean apiKey, boolean admin, boolean organizationMember, Set<String> scopes) {
		return new McpCaller(apiKey, admin, organizationMember, scopes, null);
	}

	private static McpEndpoint endpoint(String method, String scope, boolean adminOnly, boolean permitAll,
			boolean mandatoryOrganization) {
		String name = "GET".equals(method) ? "account.me" : "account.changePassword";
		return new McpEndpoint(name, "description", method, "/api/account/me", scope, adminOnly, permitAll,
				mandatoryOrganization, new String[0], java.util.Map.of("type", "object"),
				java.util.Map.of("type", "object"));
	}
}
