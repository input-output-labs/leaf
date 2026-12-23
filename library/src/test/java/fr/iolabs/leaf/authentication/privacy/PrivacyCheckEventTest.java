package fr.iolabs.leaf.authentication.privacy;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.core.ResolvableType;

import fr.iolabs.leaf.LeafContext;
import fr.iolabs.leaf.authentication.model.LeafAccount;
import fr.iolabs.leaf.eligibilities.LeafEligibility;
import fr.iolabs.leaf.eligibilities.LeafEligibilitiesService;
import fr.iolabs.leaf.organization.model.LeafOrganization;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PrivacyCheckEventTest {

	@Test
	void listenerTypeMatchesOnlyTheResourceType() {
		PrivacyViewer viewer = new PrivacyViewer(null, null, Map.of());
		PrivacyCheckEvent<String> event = new PrivacyCheckEvent<>(this, "secret", viewer);

		assertThat(listenerOf(String.class).isAssignableFrom(event.getResolvableType())).isTrue();
		assertThat(listenerOf(Integer.class).isAssignableFrom(event.getResolvableType())).isFalse();
		assertThat(event.resource()).isEqualTo("secret");
		assertThat(event.viewer()).isSameAs(viewer);
		assertThat(event.meta().scope()).isNull();
		assertThat(event.parent()).isNull();
		assertThat(event.field()).isNull();
		assertThat(event.ancestors()).isEmpty();
		assertThat(event.handlers()).isEmpty();
		event.handledBy(PrivacyCheckEventTest.class);
		event.handledBy(String.class);
		assertThat(event.handlers()).containsExactly(PrivacyCheckEventTest.class, String.class);
		assertThatThrownBy(() -> event.handledBy(null)).isInstanceOf(IllegalArgumentException.class);
	}

	@Test
	void explicitTypeWinsOverTheRuntimeClass() {
		PrivacyViewer viewer = new PrivacyViewer(null, null, Map.of());
		PrivacyCheckEvent<CharSequence> event = new PrivacyCheckEvent<>(this, "secret", CharSequence.class, viewer);

		assertThat(listenerOf(CharSequence.class).isAssignableFrom(event.getResolvableType())).isTrue();
		assertThat(listenerOf(String.class).isAssignableFrom(event.getResolvableType())).isFalse();
	}

	@Test
	void viewerReusesTheConnectedAccountAndOrganization() {
		LeafContext context = new LeafContext();
		LeafAccount account = new LeafAccount();
		account.setId("acc-1");
		LeafOrganization organization = new LeafOrganization();
		organization.setId("org-1");
		context.setAccount(account);
		context.setOrganization(organization);
		CountingEligibilities eligibilities = new CountingEligibilities();
		PrivacyViewerService service = new PrivacyViewerService(context, eligibilities);

		PrivacyViewer first = service.current();
		PrivacyViewer second = service.current();

		assertThat(second).isSameAs(first);
		assertThat(first.account()).isSameAs(account);
		assertThat(first.organization()).isSameAs(organization);
		assertThat(first.eligibilities()).containsKey("seeAdmin");
		assertThat(eligibilities.calls).isEqualTo(1);
		assertThatThrownBy(() -> first.eligibilities().put("other", new LeafEligibility(true)))
				.isInstanceOf(UnsupportedOperationException.class);
	}

	@Test
	void eventCarriesTheEndpointScope() throws Exception {
		PrivacyViewer viewer = new PrivacyViewer(null, null, Map.of());
		PrivacyMeta meta = PrivacyMeta.from(new org.springframework.core.MethodParameter(
				PrivacyCheckEventTest.class.getDeclaredMethod("scoped"), -1));
		PrivacyCheckEvent<String> event = new PrivacyCheckEvent<>(this, "secret", viewer, meta);

		assertThat(event.meta().scope()).isEqualTo("account:read");
		assertThat(PrivacyMeta.from(new org.springframework.core.MethodParameter(
				PrivacyCheckEventTest.class.getDeclaredMethod("listenerTypeMatchesOnlyTheResourceType"), -1)).scope())
				.isNull();

		LeafContext context = new LeafContext();
		PrivacyViewerService service = new PrivacyViewerService(context, new CountingEligibilities());
		PrivacyMeta stored = service.remember(meta);
		assertThat(service.remember(PrivacyMeta.none())).isSameAs(stored);
		assertThat(stored.scope()).isEqualTo("account:read");
	}

	@fr.iolabs.leaf.common.annotations.Scope("account:read")
	@SuppressWarnings("unused")
	private String scoped() {
		return null;
	}

	private static ResolvableType listenerOf(Class<?> resourceType) {
		return ResolvableType.forClassWithGenerics(PrivacyCheckEvent.class, resourceType);
	}

	static class CountingEligibilities extends LeafEligibilitiesService {
		int calls;

		@Override
		public Map<String, LeafEligibility> getEligibilities() {
			this.calls++;
			Map<String, LeafEligibility> eligibilities = new HashMap<>();
			eligibilities.put("seeAdmin", new LeafEligibility(true));
			return eligibilities;
		}
	}
}
