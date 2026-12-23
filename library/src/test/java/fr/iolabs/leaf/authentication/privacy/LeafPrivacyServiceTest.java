package fr.iolabs.leaf.authentication.privacy;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import fr.iolabs.leaf.LeafContext;
import fr.iolabs.leaf.authentication.model.profile.LeafAccountProfile;
import fr.iolabs.leaf.eligibilities.LeafEligibilitiesService;
import fr.iolabs.leaf.eligibilities.LeafEligibility;

import static org.assertj.core.api.Assertions.assertThat;

class LeafPrivacyServiceTest {

	@Test
	void copiesTheProfileAndPublishesPrivacyCheckEvent() {
		LeafAccountProfile original = new LeafAccountProfile();
		original.setLastname("Dupont");
		List<Object> published = new ArrayList<>();
		PrivacyViewerService viewers = new PrivacyViewerService(new LeafContext(), new EmptyEligibilities());
		LeafPrivacyService service = new LeafPrivacyService(published::add, viewers);

		LeafAccountProfile result = service.protectProfile("acc-1", original);

		assertThat(result).isNotSameAs(original);
		assertThat(result.getLastname()).isEqualTo("Dupont");
		assertThat(published).hasSize(1);
		@SuppressWarnings("unchecked")
		PrivacyCheckEvent<LeafAccountProfile> privacyEvent = (PrivacyCheckEvent<LeafAccountProfile>) published.get(0);
		assertThat(privacyEvent.resource()).isSameAs(result);
	}

	static class EmptyEligibilities extends LeafEligibilitiesService {
		@Override
		public Map<String, LeafEligibility> getEligibilities() {
			return Map.of();
		}
	}
}
