package fr.iolabs.leaf.authentication.privacy;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import fr.iolabs.leaf.authentication.model.AccountVerification;
import fr.iolabs.leaf.authentication.model.CommunicationAgreement;
import fr.iolabs.leaf.authentication.model.LeafAccount;
import fr.iolabs.leaf.authentication.model.authentication.PrivateToken;
import fr.iolabs.leaf.authentication.model.profile.LeafAccountProfile;

import static org.assertj.core.api.Assertions.assertThat;

class LeafAccountPrivacyListenerTest {

	@Test
	void stripsSecretsAndNotifiesProfileListeners() {
		LeafAccount account = account();
		LeafAccountProfile originalProfile = account.getProfile();
		List<Object> published = new ArrayList<>();
		LeafAccountPrivacyListener listener = new LeafAccountPrivacyListener(published::add);
		PrivacyCheckEvent<LeafAccount> event = new PrivacyCheckEvent<>(this, account, new PrivacyViewer(null, null, Map.of()));

		listener.onAccount(event);

		assertThat(account.getPassword()).isNull();
		assertThat(account.getResetPasswordKey()).isNull();
		assertThat(account.getHashedSessionTokens()).isNull();
		assertThat(account.getPrivateTokens()).allSatisfy(token -> assertThat(token.getSecretKey()).isNull());
		assertThat(account.getAuthentication().getPassword()).isNull();
		assertThat(account.getAuthentication().getHashedSessionTokens()).isNull();
		assertThat(account.getAuthentication().getPrivateTokens()).allSatisfy(token -> assertThat(token.getSecretKey()).isNull());
		assertThat(account.getAccountVerification().getHashedEmailVerificationCode()).isNull();
		assertThat(account.getAccountVerification().getHashedMobileVerificationCode()).isNull();
		assertThat(account.getCommunication()).isNull();
		assertThat(account.getGenericData()).isNull();
		assertThat(account.getProfile()).isNotSameAs(originalProfile);
		assertThat(account.getProfile().getLastname()).isEqualTo("Dupont");
		assertThat(published).hasSize(1);
		LeafAccountProfilePrivacyEvent profileEvent = (LeafAccountProfilePrivacyEvent) published.get(0);
		assertThat(profileEvent.accountId()).isEqualTo("acc-1");
		assertThat(profileEvent.profile()).isSameAs(account.getProfile());
		assertThat(event.handlers()).containsExactly(LeafAccountPrivacyListener.class);
	}

	@Test
	void keepsGenericDataForAnAdminViewer() {
		LeafAccount account = account();
		LeafAccount admin = new LeafAccount();
		admin.setAdmin(true);
		LeafAccountPrivacyListener listener = new LeafAccountPrivacyListener(event -> {
		});

		listener.onAccount(new PrivacyCheckEvent<>(this, account, new PrivacyViewer(admin, null, Map.of())));

		assertThat(account.getGenericData()).containsEntry("k", "v");
		assertThat(account.getPassword()).isNull();
	}

	private static LeafAccount account() {
		LeafAccount account = new LeafAccount();
		account.setId("acc-1");
		account.setPassword("secret");
		account.setResetPasswordKey("reset");
		account.setHashedSessionTokens(Set.of("session"));
		account.setPrivateTokens(Set.of(new PrivateToken("api", "acc-1", null, "secret-key")));
		account.getAuthentication().setPassword("auth-secret");
		account.getAuthentication().setResetPasswordKey("auth-reset");
		account.getAuthentication().setHashedSessionTokens(Set.of("auth-session"));
		account.getAuthentication().setPrivateTokens(Set.of(new PrivateToken("api", "acc-1", null, "auth-key")));
		AccountVerification verification = new AccountVerification();
		verification.setHashedEmailVerificationCode("email-code");
		verification.setHashedMobileVerificationCode("mobile-code");
		account.setAccountVerification(verification);
		account.setCommunication(new CommunicationAgreement());
		account.setGenericData(Map.of("k", "v"));
		account.getProfile().setLastname("Dupont");
		return account;
	}
}
