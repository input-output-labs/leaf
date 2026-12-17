package fr.iolabs.leaf.authentication.privacy;

import org.springframework.core.MethodParameter;

import fr.iolabs.leaf.common.annotations.Scope;

/**
 * Données de la requête, identiques pour chaque ressource de la réponse.
 * Le scope est celui de l'annotation {@link Scope} du endpoint, absent s'il n'y en a pas.
 */
public final class PrivacyMeta {

	static final String CONTEXT_KEY = "_leaf_privacy_meta";

	private static final PrivacyMeta NONE = new PrivacyMeta(null);

	private final String scope;

	private PrivacyMeta(String scope) {
		this.scope = scope;
	}

	public static PrivacyMeta none() {
		return NONE;
	}

	public static PrivacyMeta from(MethodParameter returnType) {
		if (returnType == null) {
			return NONE;
		}
		Scope scope = returnType.getMethodAnnotation(Scope.class);
		if (scope == null || scope.value() == null || scope.value().isBlank()) {
			return NONE;
		}
		return new PrivacyMeta(scope.value());
	}

	public String scope() {
		return this.scope;
	}
}
