package fr.iolabs.leaf.organization.membership;

import fr.iolabs.leaf.authentication.model.LeafAccount;
import fr.iolabs.leaf.common.annotations.AdminOnly;
import fr.iolabs.leaf.common.pagination.ListWindow;
import fr.iolabs.leaf.common.pagination.PaginationResponse;
import fr.iolabs.leaf.common.annotations.Scope;
import fr.iolabs.leaf.common.annotations.LeafEligibilityCheck;
import fr.iolabs.leaf.common.annotations.MCPInclude;
import fr.iolabs.leaf.common.annotations.MandatoryOrganization;
import fr.iolabs.leaf.common.errors.BadRequestException;
import fr.iolabs.leaf.organization.actions.SetMemberRoleAction;
import fr.iolabs.leaf.organization.membership.actions.AddUserToOrganizationAction;
import fr.iolabs.leaf.organization.membership.actions.InviteUserToOrganizationAction;
import fr.iolabs.leaf.organization.model.LeafOrganization;
import fr.iolabs.leaf.organization.model.dto.OrganizationCandidatureData;
import fr.iolabs.leaf.organization.model.dto.OrganizationInvitationData;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/organizations")
public class LeafOrganizationMembershipController {

	@Autowired
	private LeafOrganizationMembershipService organizationMembershipService;

	@CrossOrigin
	@AdminOnly
	@Scope("admin:organization:write")
	@MCPInclude(name = "organization.addMembers", description = "Ajoute des membres à une organisation")
	@PostMapping("/{organizationId}/members")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void addUsersToOrganization(@PathVariable String organizationId,
			@RequestBody AddUserToOrganizationAction action) {
		this.organizationMembershipService.addUsersToOrganization(organizationId, action.getAccountIds());
	}

	@CrossOrigin
	@Scope("organization:read")
	@MCPInclude(name = "organization.members", description = "Liste les membres d'une organisation")
	@GetMapping("/{organizationId}/members")
	public PaginationResponse<LeafAccount> listOrganizationUsers(
			@PathVariable String organizationId,
			@RequestParam(required = false) Integer limit,
			@RequestParam(required = false) Integer offset) {
		return ListWindow.apply(this.organizationMembershipService.listUsers(organizationId), limit, offset);
	}

	@CrossOrigin
	@LeafEligibilityCheck({"manageMembers"})
	@Scope("organization:write")
	@MCPInclude(name = "organization.removeMember", description = "Retire un membre de l'organisation sélectionnée")
	@DeleteMapping("/selected/members/{accountId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void removeUserFromOrganization(@PathVariable String accountId) {
		if (accountId == null || accountId.isBlank()) {
			throw new BadRequestException("Account id must not be empty");
		}
		this.organizationMembershipService.removeUserFromOrganization(accountId);
	}

	@CrossOrigin
	@LeafEligibilityCheck({"manageMembers"})
	@Scope("organization:write")
	@MCPInclude(name = "organization.setMemberRole", description = "Change le rôle d'un membre de l'organisation sélectionnée")
	@PatchMapping("/selected/members/{accountId}/role")
	public LeafOrganization setUserRole(@PathVariable String accountId, @RequestBody SetMemberRoleAction action) {
		if (accountId == null || accountId.isBlank()) {
			throw new BadRequestException("Account id must not be empty");
		}
		return this.organizationMembershipService.setUserRole(accountId, action.getRole());
	}

	@CrossOrigin
	@LeafEligibilityCheck({"manageMembers"})
	@Scope("organization:write")
	@MCPInclude(name = "organization.invite", description = "Invite un utilisateur dans l'organisation sélectionnée")
	@PostMapping("/selected/invitations")
	public LeafOrganization inviteUserToOrganization(@RequestBody InviteUserToOrganizationAction action) {
		return this.organizationMembershipService.inviteUserToOrganization(action.getEmail());
	}

	@CrossOrigin
	@Scope("organization:read")
	@MCPInclude(name = "organization.invitation", description = "Lit une invitation d'organisation")
	@GetMapping("/{organizationId}/invitations/{email}")
	public OrganizationInvitationData getInvitationData(@PathVariable String organizationId,
			@PathVariable String email) {
		if (email == null || email.isBlank()) {
			throw new BadRequestException("Email must not be empty");
		}
		return this.organizationMembershipService.getInvitationData(organizationId, email);
	}

	@CrossOrigin
	@LeafEligibilityCheck({"manageMembers"})
	@Scope("organization:write")
	@MCPInclude(name = "organization.cancelInvitation", description = "Annule une invitation de l'organisation sélectionnée")
	@PostMapping("/selected/invitations/{email}/cancel")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void cancelInvitation(@PathVariable String email) {
		if (email == null || email.isBlank()) {
			throw new BadRequestException("Email must not be empty");
		}
		this.organizationMembershipService.cancelInvitation(email);
	}

	@CrossOrigin
	@Scope("organization:write")
	@MCPInclude(name = "organization.acceptInvitation", description = "Accepte une invitation d'organisation")
	@PostMapping("/{organizationId}/invitations/{email}/accept")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void acceptInvitation(@PathVariable String organizationId, @PathVariable String email) {
		if (email == null || email.isBlank()) {
			throw new BadRequestException("Email must not be empty");
		}
		this.organizationMembershipService.acceptInvitation(organizationId, email);
	}

	@CrossOrigin
	@Scope("organization:write")
	@MCPInclude(name = "organization.declineInvitation", description = "Refuse une invitation d'organisation")
	@PostMapping("/{organizationId}/invitations/{email}/decline")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void declineInvitation(@PathVariable String organizationId, @PathVariable String email) {
		if (email == null || email.isBlank()) {
			throw new BadRequestException("Email must not be empty");
		}
		this.organizationMembershipService.declineInvitation(organizationId, email);
	}

	@CrossOrigin
	@MandatoryOrganization
	@Scope("organization:write")
	@MCPInclude(name = "organization.enableCandidatures", description = "Active ou désactive les candidatures de l'organisation sélectionnée")
	@PostMapping("/selected/candidature-management/enable")
	public LeafOrganization enableCandidatureManagement(@RequestBody boolean enable) {
		return this.organizationMembershipService.enableCandidatureManagement(enable);
	}

	@CrossOrigin
	@Scope("organization:write")
	@MCPInclude(name = "organization.candidate", description = "Dépose une candidature à une organisation")
	@PostMapping("/{organizationId}/candidature-management/candidate")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void candidateToOrganization(@PathVariable String organizationId, @RequestBody String role) {
		this.organizationMembershipService.candidateToOrganization(organizationId, role);
	}

	@CrossOrigin
	@Scope("organization:read")
	@MCPInclude(name = "organization.candidature", description = "Lit les données de candidature d'une organisation")
	@GetMapping("/{organizationId}/candidature-management/{role}")
	public OrganizationCandidatureData getOrganizationCandidatureData(@PathVariable String organizationId, @PathVariable String role) {
		return this.organizationMembershipService.getOrganizationCandidatureData(organizationId, role);
	}

	@CrossOrigin
	@MandatoryOrganization
	@Scope("organization:write")
	@MCPInclude(name = "organization.acceptCandidature", description = "Accepte une candidature de l'organisation sélectionnée")
	@PostMapping("/selected/candidature-management/candidatures/{email}/accept")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void acceptCandidature(@PathVariable String email) {
		if (email == null || email.isBlank()) {
			throw new BadRequestException("Email must not be empty");
		}
		this.organizationMembershipService.acceptCandidature(email);
	}

	@CrossOrigin
	@Scope("organization:write")
	@MCPInclude(name = "organization.declineCandidature", description = "Refuse une candidature de l'organisation sélectionnée")
	@PostMapping("/selected/candidature-management/candidatures/{email}/decline")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void declineCandidature(@PathVariable String email) {
		if (email == null || email.isBlank()) {
			throw new BadRequestException("Email must not be empty");
		}
		this.organizationMembershipService.declineCandidature(email);
	}

}