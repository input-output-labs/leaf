package fr.iolabs.leaf.organization.policies;

import fr.iolabs.leaf.common.annotations.LeafEligibilityCheck;
import fr.iolabs.leaf.common.annotations.MCPInclude;
import fr.iolabs.leaf.common.annotations.Scope;
import fr.iolabs.leaf.common.errors.BadRequestException;
import fr.iolabs.leaf.organization.membership.actions.AddRoleToOrganizationAction;
import fr.iolabs.leaf.organization.model.LeafOrganization;
import fr.iolabs.leaf.organization.model.OrganizationRole;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/organizations/selected/policies")
public class LeafOrganizationPoliciesController {

	@Autowired
	private LeafOrganizationPoliciesService organizationPoliciesService;

	@CrossOrigin
	@LeafEligibilityCheck({"managePolicies"})
	@Scope("organization:write")
	@MCPInclude(name = "organization.createRole", description = "Crée un rôle dans l'organisation sélectionnée")
	@PostMapping("/roles")
	public LeafOrganization createNewRole(@RequestBody AddRoleToOrganizationAction action) {
		String newRoleName = action.getName();
		if (newRoleName == null || newRoleName.isBlank()) {
			throw fr.iolabs.leaf.common.errors.ValidationException.field("name", "REQUIRED", "Name must not be empty");
		}
		return this.organizationPoliciesService.createNewRole(newRoleName);
	}

	@CrossOrigin
	@LeafEligibilityCheck({"managePolicies"})
	@Scope("organization:write")
	@MCPInclude(name = "organization.updateRole", description = "Met à jour un rôle de l'organisation sélectionnée")
	@PatchMapping("/roles/{roleName}")
	public LeafOrganization updateRole(@PathVariable String roleName, @RequestBody OrganizationRole role) {
		if (roleName == null || roleName.isBlank()) {
			throw new BadRequestException("Role name must not be empty");
		}
		return this.organizationPoliciesService.updateRole(roleName, role);
	}

	@CrossOrigin
	@LeafEligibilityCheck({"managePolicies"})
	@Scope("organization:write")
	@MCPInclude(name = "organization.deleteRole", description = "Supprime un rôle de l'organisation sélectionnée")
	@DeleteMapping("/roles/{roleName}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void deleteRole(@PathVariable String roleName) {
		if (roleName == null || roleName.isBlank()) {
			throw new BadRequestException("Role name must not be empty");
		}
		this.organizationPoliciesService.deleteRole(roleName);
	}
}