package fr.iolabs.leaf.authentication.privacy;

import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationListener;
import org.springframework.context.event.EventListener;

import fr.iolabs.leaf.authentication.model.LeafAccount;
import fr.iolabs.leaf.authentication.model.profile.LeafAccountProfile;
import fr.iolabs.leaf.organization.model.LeafOrganization;

import static org.assertj.core.api.Assertions.assertThat;

class PrivacyTypeRegistryTest {

	@Test
	void collectsGenericListenerTypes() {
		assertThat(PrivacyTypeRegistry.resourceTypesDeclaredOn(AccountListener.class)).containsExactly(LeafAccount.class);
		assertThat(PrivacyTypeRegistry.resourceTypesDeclaredOn(LeafAccountProfilePrivacyListener.class))
				.containsExactly(LeafAccountProfile.class);
		assertThat(PrivacyTypeRegistry.resourceTypesDeclaredOn(OrganizationListener.class))
				.containsExactly(LeafOrganization.class);
		assertThat(PrivacyTypeRegistry.resourceTypesDeclaredOn(RawListener.class)).isEmpty();
	}

	static class AccountListener {
		@EventListener
		public void onAccount(PrivacyCheckEvent<LeafAccount> event) {
		}
	}

	static class OrganizationListener implements ApplicationListener<PrivacyCheckEvent<LeafOrganization>> {
		@Override
		public void onApplicationEvent(PrivacyCheckEvent<LeafOrganization> event) {
		}
	}

	static class RawListener {
		@EventListener
		public void onAnything(PrivacyCheckEvent<?> event) {
		}
	}
}
