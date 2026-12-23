package fr.iolabs.leaf.authentication.privacy;

import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import fr.iolabs.leaf.authentication.model.AccountVerification;
import fr.iolabs.leaf.authentication.model.LeafAccount;
import fr.iolabs.leaf.authentication.model.authentication.LeafAccountAuthentication;
import fr.iolabs.leaf.authentication.model.authentication.PrivateToken;
import fr.iolabs.leaf.authentication.model.profile.LeafAccountProfile;

@Service
public class LeafAccountPrivacyListener {

	@EventListener
	public void onAccount(PrivacyCheckEvent<LeafAccount> event) {
		LeafAccount account = event.resource();
		LeafAccount viewer = event.viewer().account();
		if (account.getAuthentication() != null) {
			account.setAuthentication(this.protectAuthentication(account.getAuthentication()));
		}
		if (account.getAccountVerification() != null) {
			account.setAccountVerification(this.protectAccountVerification(account.getAccountVerification()));
		}
		account.setPassword(null);
		account.setResetPasswordKey(null);
		account.setHashedSessionTokens(null);
		account.setPrivateTokens(this.protectTokens(account.getPrivateTokens()));
		if (account.getProfile() != null) {
			LeafAccountProfile profile = new LeafAccountProfile(account.getProfile());
			account.setProfile(profile);
		}
		account.setCommunication(null);
		if (viewer == null || !viewer.isAdmin()) {
			account.setGenericData(null);
		}
		event.handledBy(getClass());
	}

	private LeafAccountAuthentication protectAuthentication(LeafAccountAuthentication authentication) {
		LeafAccountAuthentication result = new LeafAccountAuthentication(authentication);
		result.setPassword(null);
		result.setResetPasswordKey(null);
		result.setHashedSessionTokens(null);
		result.setPrivateTokens(this.protectTokens(result.getPrivateTokens()));
		return result;
	}

	private AccountVerification protectAccountVerification(AccountVerification accountVerification) {
		AccountVerification result = new AccountVerification(accountVerification);
		result.setHashedEmailVerificationCode(null);
		result.setHashedMobileVerificationCode(null);
		return result;
	}

	private Set<PrivateToken> protectTokens(Set<PrivateToken> tokens) {
		if (tokens == null) {
			return null;
		}
		return tokens.stream().map(this::protectPrivateToken).collect(Collectors.toSet());
	}

	private PrivateToken protectPrivateToken(PrivateToken privateToken) {
		PrivateToken result = new PrivateToken(privateToken);
		result.setSecretKey(null);
		return result;
	}
}
