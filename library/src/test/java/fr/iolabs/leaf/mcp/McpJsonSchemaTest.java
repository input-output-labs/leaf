package fr.iolabs.leaf.mcp;

import java.lang.reflect.Method;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import fr.iolabs.leaf.authentication.actions.ChangePasswordAction;
import fr.iolabs.leaf.authentication.actions.LeafAccountActionController;
import fr.iolabs.leaf.authentication.model.LeafAccount;
import fr.iolabs.leaf.common.pagination.PaginationResponse;

import static org.assertj.core.api.Assertions.assertThat;

class McpJsonSchemaTest {

	@Test
	void requestGroupsPathQueryAndBody() throws Exception {
		Method method = Sample.class.getMethod("update", String.class, Integer.class, ChangePasswordAction.class);
		Map<String, Object> request = McpJsonSchema.requestOf(method);

		assertThat(request.get("required")).isEqualTo(java.util.List.of("path", "body"));
		Map<String, Object> properties = properties(request);
		assertThat(properties(properties.get("path"))).containsKey("id");
		assertThat(properties(properties.get("query"))).containsKey("limit");
		assertThat(properties(properties.get("query")).get("limit")).isEqualTo(Map.of("type", "integer"));
		assertThat(cast(properties.get("query"))).doesNotContainKey("required");
		Map<String, Object> body = properties(properties.get("body"));
		assertThat(body).containsKeys("oldPassword", "newPassword");
		assertThat(body.get("oldPassword")).isEqualTo(Map.of("type", "string"));
	}

	@Test
	void responseUnwrapsPaginationItems() throws Exception {
		Method method = Sample.class.getMethod("update", String.class, Integer.class, ChangePasswordAction.class);
		Map<String, Object> response = McpJsonSchema.responseOf(method);

		assertThat(response.get("title")).isEqualTo("PaginationResponse");
		Map<String, Object> items = properties(response).get("items") instanceof Map
				? cast(properties(response).get("items"))
				: Map.of();
		assertThat(items.get("type")).isEqualTo("array");
		assertThat(items.get("items")).isEqualTo(Map.of("type", "string"));
		assertThat(properties(properties(response).get("pagination"))).containsKeys("total", "limit", "offset", "hasMore");
	}

	@Test
	void voidResponseIsNull() throws Exception {
		Method method = Sample.class.getMethod("empty");
		assertThat(McpJsonSchema.responseOf(method)).isEqualTo(Map.of("type", "null"));
	}

	@Test
	void accountSchemaStopsOnCycles() throws Exception {
		Method method = Sample.class.getMethod("me");
		Map<String, Object> response = McpJsonSchema.responseOf(method);

		assertThat(response.get("title")).isEqualTo("LeafAccount");
		assertThat(properties(response)).containsKeys("email", "admin", "profile");
	}

	@Test
	void scopesEndpointUsesParameterNames() throws Exception {
		Method method = LeafAccountActionController.class.getMethod("listScopes", Integer.class, Integer.class);
		Map<String, Object> query = properties(properties(McpJsonSchema.requestOf(method)).get("query"));

		assertThat(query).containsKeys("limit", "offset");
	}

	@SuppressWarnings("unchecked")
	private static Map<String, Object> properties(Object schema) {
		return (Map<String, Object>) ((Map<String, Object>) schema).get("properties");
	}

	@SuppressWarnings("unchecked")
	private static Map<String, Object> cast(Object schema) {
		return (Map<String, Object>) schema;
	}

	static class Sample {
		public PaginationResponse<String> update(@PathVariable("id") String id,
				@RequestParam(name = "limit", required = false) Integer limit, @RequestBody ChangePasswordAction body) {
			return null;
		}

		public void empty() {
		}

		public LeafAccount me() {
			return null;
		}
	}
}
