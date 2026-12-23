package fr.iolabs.leaf.authentication.privacy;

import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import fr.iolabs.leaf.authentication.model.profile.LeafAccountProfile;

/**
 * Enregistre {@link LeafAccountProfile} comme type privacy.
 * {@link PrivacyResponseAdvice} publie alors {@code PrivacyCheckEvent<LeafAccountProfile>}
 * dès qu'un profil sort dans la réponse, y compris après la copie faite par
 * {@link LeafAccountPrivacyListener}.
 */
@Service
public class LeafAccountProfilePrivacyListener {

	@EventListener
	public void onProfile(PrivacyCheckEvent<LeafAccountProfile> event) {
		event.handledBy(getClass());
	}
}
