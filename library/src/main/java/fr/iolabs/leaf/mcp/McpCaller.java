package fr.iolabs.leaf.mcp;

import java.util.Set;

import fr.iolabs.leaf.authentication.model.LeafAccount;

final class McpCaller {

	final boolean apiKey;
	final boolean admin;
	final boolean organizationMember;
	final Set<String> scopes;
	final LeafAccount account;

	McpCaller(boolean apiKey, boolean admin, boolean organizationMember, Set<String> scopes, LeafAccount account) {
		this.apiKey = apiKey;
		this.admin = admin;
		this.organizationMember = organizationMember;
		this.scopes = scopes == null ? Set.of() : Set.copyOf(scopes);
		this.account = account;
	}
}
