package fr.iolabs.leaf.organization;

import fr.iolabs.leaf.LeafContext;
import fr.iolabs.leaf.authentication.model.LeafAccount;
import fr.iolabs.leaf.authentication.model.profile.LeafAccountProfile;
import fr.iolabs.leaf.common.ResourceResponses;
import fr.iolabs.leaf.common.pagination.ListWindow;
import fr.iolabs.leaf.common.pagination.PaginationResponse;
import fr.iolabs.leaf.common.annotations.AdminOnly;
import fr.iolabs.leaf.common.annotations.MCPInclude;
import fr.iolabs.leaf.common.annotations.Scope;
import fr.iolabs.leaf.common.errors.NotFoundException;
import fr.iolabs.leaf.eligibilities.LeafEligibility;
import fr.iolabs.leaf.eligibilities.LeafOrganizationEligibilitiesComposer;
import fr.iolabs.leaf.organization.actions.CreateOrganizationAction;
import fr.iolabs.leaf.organization.model.LeafOrganization;
import fr.iolabs.leaf.organization.policies.LeafOrganizationPoliciesService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

import javax.annotation.Resource;

@RestController
@RequestMapping("/api/organizations")
public class LeafOrganizationController {
	@Resource(name = "coreContext")
	private LeafContext coreContext;

	@Autowired
	private LeafOrganizationService organizationService;

	@Autowired
	private LeafOrganizationPoliciesService organizationPoliciesService;

	@Autowired
	private LeafOrganizationRepository organizationRepository;

	@Autowired
	private LeafOrganizationEligibilitiesComposer organizationEligibilitiesService;

	@CrossOrigin
	@AdminOnly
	@Scope("admin:organization:read")
	@MCPInclude(name = "organization.list", description = "Liste les organisations")
	@GetMapping
	public PaginationResponse<LeafOrganization> listOrganizations(
			@RequestParam(required = false) String nameFilter,
			@RequestParam(required = false) Integer limit,
			@RequestParam(required = false) Integer offset) {
		return ListWindow.apply(this.organizationService.listAll(nameFilter, null), limit, offset);
	}

	@CrossOrigin
	@AdminOnly
	@Scope("admin:organization:read")
	@MCPInclude(name = "organization.search", description = "Recherche des organisations")
	@PostMapping("/search")
	public PaginationResponse<LeafOrganization> searchOrganizations(
			@RequestBody(required = false) OrganizationSearchCriteria criteria) {
		return this.organizationService.search(criteria != null ? criteria : new OrganizationSearchCriteria());
	}

	@CrossOrigin
	@AdminOnly
	@Scope("admin:organization:write")
	@MCPInclude(name = "organization.create", description = "Crée une organisation")
	@PostMapping
	public ResponseEntity<LeafOrganization> createOrganization(@RequestBody CreateOrganizationAction action) {
		LeafOrganization organization = this.organizationService.create(action);
		return ResourceResponses.created(organization.getId(), organization);
	}

	public LeafOrganization protectOrganization(LeafOrganization organization) {
		List<LeafOrganization> protectedOrganizations = this.protectOrganizations(List.of(organization));
		return protectedOrganizations.size() > 0 ? protectedOrganizations.get(0) : null;
	}

	public List<LeafOrganization> protectOrganizations(Iterable<LeafOrganization> organizations) {
		List<LeafOrganization> organizationList = StreamSupport.stream(organizations.spliterator(), false)
				.collect(Collectors.toList());
		List<LeafOrganization> organizationsReturned = new ArrayList<>();
		for (LeafOrganization organization : organizationList) {
			Map<String, LeafEligibility> eligibilities = new HashMap<>();
			this.organizationEligibilitiesService.getEligibilities(this.coreContext.getAccount(), organization,
					eligibilities, List.of("seeOrganization", "seeMembers", "seePolicies"));
			LeafEligibility seeOrganization = eligibilities.get("seeOrganization");
			LeafEligibility seeMembers = eligibilities.get("seeMembers");
			LeafEligibility seePolicies = eligibilities.get("seePolicies");
			boolean isAdmin = coreContext.getAccount() != null && coreContext.getAccount().isAdmin();
			boolean canSeeOrganization = isAdmin || seeOrganization != null && seeOrganization.eligible;
			boolean canSeeMembers = isAdmin || seeMembers != null && seeMembers.eligible;
			boolean canSeePolicies = isAdmin || seePolicies != null && seePolicies.eligible;
			
			if (!canSeeOrganization) {
				organization.setMetadata(null);
				organization.setModules(null);
			}
			if (canSeeOrganization) {
				organizationsReturned.add(organization);
			}
			if (!canSeeMembers) {
				organization.setMembers(null);
				organization.setInvitations(null);
			}
			if (!canSeePolicies) {
				organization.setPolicies(null);
			}
			
			if (!isAdmin) {
				organization.setGenericData(null);
			}
		}
		return organizationsReturned;
	}

	public List<LeafOrganization> listAllMyOrganizations() {
		return this.protectOrganizations(this.organizationService.getByIds(coreContext.getAccount().getOrganizationIds()));
	}

	@CrossOrigin
	@Scope("organization:read")
	@MCPInclude(name = "organization.mine", description = "Liste les organisations du compte connecté")
	@GetMapping("/mine")
	public PaginationResponse<LeafOrganization> listMyOrganizations(
			@RequestParam(required = false) Integer limit,
			@RequestParam(required = false) Integer offset) {
		return ListWindow.apply(this.listAllMyOrganizations(), limit, offset);
	}

	@CrossOrigin
	@Scope("organization:read")
	@MCPInclude(name = "organization.get", description = "Lit une organisation")
	@GetMapping("/{organizationId}")
	public LeafOrganization getOrganizationById(@PathVariable String organizationId) {
		return this.protectOrganization(this.organizationService.getById(organizationId).orElseThrow(NotFoundException::new));
	}

	@CrossOrigin
	@Scope("organization:write")
	@MCPInclude(name = "organization.updateProfile", description = "Met à jour le profil d'une organisation")
	@PostMapping("/{organizationId}/profile")
	public LeafOrganization updateProfile(@PathVariable String organizationId,
			@RequestBody LeafAccountProfile profile) {
		return this.protectOrganization(this.organizationService.updateProfile(organizationId, profile));
	}

	@CrossOrigin
	@AdminOnly
	@Scope("admin:organization:write")
	@MCPInclude(name = "organization.updateGenericData", description = "Met à jour les données génériques d'une organisation")
	@PostMapping("/{organizationId}/genericData")
	public LeafOrganization updateGenericData(@PathVariable String organizationId, @RequestBody Map<String, String> genericData) {
		Optional<LeafOrganization> optOrganization = this.organizationRepository.findById(organizationId);
		if (optOrganization.isEmpty()) {
			throw new NotFoundException("No existing organization with id=" + organizationId);
		}

		LeafOrganization organization = optOrganization.get();
		if (organization.getGenericData() == null) {
			organization.setGenericData(new HashMap<>());
		}

		for(Map.Entry<String, String> entry : genericData.entrySet()) {
			organization.getGenericData().put(entry.getKey(), entry.getValue());
		}

		return this.protectOrganization(this.organizationRepository.save(organization));
	}

	@CrossOrigin
	@AdminOnly
	@Scope("admin:organization:write")
	@MCPInclude(name = "organization.updateFlags", description = "Met à jour les flags d'une organisation")
	@PostMapping("/{organizationId}/flags")
	public LeafOrganization updateFlags(@PathVariable String organizationId, @RequestBody List<String> flags) {
		Optional<LeafOrganization> optOrganization = this.organizationRepository.findById(organizationId);
		if (optOrganization.isEmpty()) {
			throw new NotFoundException("No existing organization with id=" + organizationId);
		}

		LeafOrganization organization = optOrganization.get();
		organization.setFlags(flags == null ? List.of() : flags);
		return this.protectOrganization(this.organizationRepository.save(organization));
	}

	@CrossOrigin
	@AdminOnly
	@Scope("admin:organization:write")
	@MCPInclude(name = "organization.refreshPolicies", description = "Recalcule les politiques de toutes les organisations")
	@PostMapping("/all/policies/refresh")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void refreshAllOrganizationsPolicies() {
		List<LeafOrganization> all = this.organizationRepository.findAll();
		all.forEach((organization) -> this.organizationPoliciesService.refreshOrganizationPolicies(organization));
		this.organizationRepository.saveAll(all);
	}
}