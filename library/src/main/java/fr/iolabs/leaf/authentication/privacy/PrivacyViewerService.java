package fr.iolabs.leaf.authentication.privacy;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import fr.iolabs.leaf.LeafContext;
import fr.iolabs.leaf.eligibilities.LeafEligibilitiesService;

@Service
public class PrivacyViewerService {

	private final LeafContext coreContext;
	private final LeafEligibilitiesService eligibilitiesService;

	@Autowired
	public PrivacyViewerService(@Qualifier("coreContext") LeafContext coreContext,
			LeafEligibilitiesService eligibilitiesService) {
		this.coreContext = coreContext;
		this.eligibilitiesService = eligibilitiesService;
	}

	public PrivacyViewer current() {
		PrivacyViewer cached = this.coreContext.get(PrivacyViewer.class, PrivacyViewer.CONTEXT_KEY);
		if (cached != null) {
			return cached;
		}
		PrivacyViewer viewer = new PrivacyViewer(
				this.coreContext.getAccount(),
				this.coreContext.getOrganization(),
				this.eligibilitiesService.getEligibilities());
		this.coreContext.set(PrivacyViewer.CONTEXT_KEY, viewer);
		return viewer;
	}

	public PrivacyMeta remember(PrivacyMeta meta) {
		PrivacyMeta cached = this.coreContext.get(PrivacyMeta.class, PrivacyMeta.CONTEXT_KEY);
		if (cached != null) {
			return cached;
		}
		PrivacyMeta stored = meta == null ? PrivacyMeta.none() : meta;
		this.coreContext.set(PrivacyMeta.CONTEXT_KEY, stored);
		return stored;
	}
}
