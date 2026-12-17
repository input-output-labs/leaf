package fr.iolabs.leaf.authentication.privacy;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import fr.iolabs.leaf.authentication.model.profile.LeafAccountProfile;

@Service
public class LeafPrivacyService {

	private final ApplicationEventPublisher applicationEventPublisher;

	public LeafPrivacyService(ApplicationEventPublisher applicationEventPublisher) {
		this.applicationEventPublisher = applicationEventPublisher;
	}

	public LeafAccountProfile protectProfile(String accountId, LeafAccountProfile profile) {
		LeafAccountProfile result = new LeafAccountProfile(profile);
		this.applicationEventPublisher.publishEvent(new LeafAccountProfilePrivacyEvent(this, accountId, result));
		return result;
	}
}
