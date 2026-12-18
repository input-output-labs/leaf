package fr.iolabs.leaf.admin;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import fr.iolabs.leaf.common.pagination.ListWindow;

import fr.iolabs.leaf.admin.whitelisting.AuthorizedEmail;
import fr.iolabs.leaf.admin.whitelisting.WhitelistingService;
import fr.iolabs.leaf.common.annotations.AdminOnly;
import fr.iolabs.leaf.common.annotations.MCPInclude;
import fr.iolabs.leaf.common.annotations.Scope;

@RestController
@RequestMapping("/api/admin")
public class LeafAdminController {

	@Autowired
	private LeafAdminService adminService;

	@Autowired
	private WhitelistingService whitelistingService;

	@AdminOnly
	@CrossOrigin
	@Scope("admin:access:read")
	@MCPInclude(name = "admin.authorizedEmails", description = "Liste les e-mails autorisés")
	@GetMapping("/authorizedemails")
	public fr.iolabs.leaf.common.pagination.PaginationResponse<AuthorizedEmail> listAllAuthorizedEmails(
			@RequestParam(required = false) Integer limit,
			@RequestParam(required = false) Integer offset) {
		return ListWindow.apply(this.whitelistingService.listAllAuthorizedEmails(), limit, offset);
	}

	@AdminOnly
	@CrossOrigin
	@Scope("admin:access:write")
	@MCPInclude(name = "admin.addAuthorizedEmails", description = "Ajoute des e-mails autorisés")
	@PostMapping("/authorizedemails")
	public ResponseEntity<Void> addAuthorizedEmails(@RequestBody List<String> emails) {
		List<AuthorizedEmail> authorizedEmails = getEmails(emails);

		this.whitelistingService.addAuthorizedEmails(authorizedEmails);
		return ResponseEntity.noContent().build();
	}

	@AdminOnly
	@CrossOrigin
	@Scope("admin:access:write")
	@MCPInclude(name = "admin.removeAuthorizedEmails", description = "Retire des e-mails autorisés")
	@PostMapping("/authorizedemails/remove")
	public ResponseEntity<Void> removeAuthorizedEmails(@RequestBody List<String> emails) {
		List<AuthorizedEmail> authorizedEmails = getEmails(emails);

		this.whitelistingService.removeAuthorizedEmails(authorizedEmails);
		return ResponseEntity.noContent().build();
	}

	private List<AuthorizedEmail> getEmails(List<String> emails) {
		return emails.stream().map(AuthorizedEmail::new).collect(Collectors.toList());
	}

	@AdminOnly
	@CrossOrigin
	@Scope("admin:access:read")
	@MCPInclude(name = "admin.admins", description = "Liste les e-mails des administrateurs")
	@GetMapping("/admins")
	public fr.iolabs.leaf.common.pagination.PaginationResponse<String> listAllAdminsEmail(
			@RequestParam(required = false) Integer limit,
			@RequestParam(required = false) Integer offset) {
		return ListWindow.apply(this.adminService.listAllAdminsEmail(), limit, offset);
	}

	@AdminOnly
	@CrossOrigin
	@Scope("admin:access:write")
	@MCPInclude(name = "admin.addAdmin", description = "Ajoute un administrateur")
	@PostMapping("/admins")
	public ResponseEntity<Void> addAdmin(@RequestBody String newAdminAccountId) {
		this.adminService.addAdmin(newAdminAccountId);
		return ResponseEntity.noContent().build();
	}

	@AdminOnly
	@CrossOrigin
	@Scope("admin:access:write")
	@MCPInclude(name = "admin.removeAdmin", description = "Retire un administrateur")
	@DeleteMapping("/admins/{email:.*}")
	public ResponseEntity<Void> removeAdmin(@PathVariable String email) {
		this.adminService.removeAdmin(email);
		return ResponseEntity.noContent().build();
	}
}
