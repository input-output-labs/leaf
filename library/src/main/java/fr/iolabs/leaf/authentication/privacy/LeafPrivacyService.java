package fr.iolabs.leaf.authentication.privacy;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import fr.iolabs.leaf.authentication.model.profile.LeafAccountProfile;

@Service
public class LeafPrivacyService {

	private final ApplicationEventPublisher applicationEventPublisher;
	private final PrivacyViewerService viewers;

	@Autowired
	public LeafPrivacyService(ApplicationEventPublisher applicationEventPublisher, PrivacyViewerService viewers) {
		this.applicationEventPublisher = applicationEventPublisher;
		this.viewers = viewers;
	}

	public LeafAccountProfile protectProfile(String accountId, LeafAccountProfile profile) {
		LeafAccountProfile result = new LeafAccountProfile(profile);
		PrivacyCheckEvent<LeafAccountProfile> privacyEvent = new PrivacyCheckEvent<>(this, result,
				LeafAccountProfile.class, this.viewers.current(), PrivacyMeta.none());
		this.applicationEventPublisher.publishEvent(privacyEvent);
		return result;
	}
}
