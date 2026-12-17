package fr.iolabs.leaf.authentication.privacy;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import fr.iolabs.leaf.authentication.model.LeafAccount;
import fr.iolabs.leaf.eligibilities.LeafEligibility;
import fr.iolabs.leaf.organization.model.LeafOrganization;

/**
 * Lecteur de la requête : le compte et l'organisation viennent de l'intercepteur d'authentification.
 * Les éligibilités sont la carte unique produite par les composers (globales et d'organisation),
 * calculée une fois pour la requête.
 */
public final class PrivacyViewer {

	static final String CONTEXT_KEY = "_leaf_privacy_viewer";

	private final LeafAccount account;
	private final LeafOrganization organization;
	private final Map<String, LeafEligibility> eligibilities;

	PrivacyViewer(LeafAccount account, LeafOrganization organization, Map<String, LeafEligibility> eligibilities) {
		this.account = account;
		this.organization = organization;
		Map<String, LeafEligibility> copy = new HashMap<>();
		if (eligibilities != null) {
			copy.putAll(eligibilities);
		}
		this.eligibilities = Collections.unmodifiableMap(copy);
	}

	public LeafAccount account() {
		return this.account;
	}

	public LeafOrganization organization() {
		return this.organization;
	}

	public Map<String, LeafEligibility> eligibilities() {
		return this.eligibilities;
	}
}
