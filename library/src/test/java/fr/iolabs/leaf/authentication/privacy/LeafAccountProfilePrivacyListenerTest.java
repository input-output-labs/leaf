package fr.iolabs.leaf.authentication.privacy;

import java.util.Map;

import org.junit.jupiter.api.Test;

import fr.iolabs.leaf.authentication.model.profile.LeafAccountProfile;

import static org.assertj.core.api.Assertions.assertThat;

class LeafAccountProfilePrivacyListenerTest {

	@Test
	void marksTheProfileEventAsHandled() {
		LeafAccountProfile profile = new LeafAccountProfile();
		profile.setLastname("Dupont");
		PrivacyCheckEvent<LeafAccountProfile> event = new PrivacyCheckEvent<>(this, profile,
				new PrivacyViewer(null, null, Map.of()));

		new LeafAccountProfilePrivacyListener().onProfile(event);

		assertThat(event.handlers()).containsExactly(LeafAccountProfilePrivacyListener.class);
		assertThat(event.resource().getLastname()).isEqualTo("Dupont");
	}
}
