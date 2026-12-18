package fr.iolabs.leaf.authentication.actions;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import javax.annotation.Resource;
import javax.annotation.security.PermitAll;

import fr.iolabs.leaf.authentication.LeafAccountRepository;
import fr.iolabs.leaf.authentication.LeafAccountService;
import fr.iolabs.leaf.authentication.LeafScopeService;
import fr.iolabs.leaf.authentication.model.*;
import fr.iolabs.leaf.authentication.model.authentication.PrivateToken;
import fr.iolabs.leaf.authentication.model.profile.LeafAccountProfile;
import fr.iolabs.leaf.common.ResourceResponses;
import fr.iolabs.leaf.common.annotations.AdminOnly;
import fr.iolabs.leaf.common.annotations.MCPInclude;
import fr.iolabs.leaf.common.annotations.Scope;
import fr.iolabs.leaf.common.pagination.ListWindow;
import fr.iolabs.leaf.common.errors.BadRequestException;
import fr.iolabs.leaf.common.errors.NotFoundException;
import fr.iolabs.leaf.common.errors.UnauthorizedException;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import fr.iolabs.leaf.LeafContext;

@RestController
@RequestMapping("/api/account")
public class LeafAccountActionController {

	@Resource(name = "coreContext")
	private LeafContext coreContext;

	@Autowired
	private LeafAccountService accountService;

	@Autowired
	private LeafAccountRepository accountRepository;

	@Autowired
	private LeafScopeService scopeService;

	@CrossOrigin
	@PermitAll
	@MCPInclude(name = "account.register", description = "Crée un compte et ouvre une session")
	@PostMapping
	public JWT registerUser(@RequestBody RegistrationAction userRegistration) {
		return new JWT(this.accountService.registerAndLogin(userRegistration));
	}

	@CrossOrigin
	@PermitAll
	@MCPInclude(name = "account.registerWithoutLogin", description = "Crée un compte sans ouvrir de session")
	@PostMapping("/user")
	public ResponseEntity<LeafAccount> registerUserWithoutLogin(@RequestBody RegistrationAction userRegistration) {
		LeafAccount account = this.accountService.register(userRegistration);
		return ResourceResponses.created(account);
	}

	@CrossOrigin
	@PermitAll
	@MCPInclude(name = "account.login", description = "Ouvre une session")
	@PostMapping("/login")
	public JWT login(@RequestBody LoginAction accountLogin) {
		return new JWT(this.accountService.login(accountLogin));
	}

	@CrossOrigin
	@AdminOnly
	@Scope("admin:account:write")
	@MCPInclude(name = "account.delete", description = "Supprime un compte")
	@DeleteMapping("/{accountId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void deleteUser(@PathVariable String accountId) {
		this.accountService.deleteUser(accountId);
	}

	@CrossOrigin
	@Scope("account:write")
	@MCPInclude(name = "account.changePassword", description = "Change le mot de passe du compte connecté")
	@PostMapping("/me/password")
	public LeafAccount changePassword(@RequestBody ChangePasswordAction passwordChanger) {
		return this.accountService.changePassword(passwordChanger);
	}

	@CrossOrigin
	@Scope("account:read")
	@MCPInclude(name = "account.scopes", description = "Scopes déclarés sur les endpoints")
	@GetMapping("/scopes")
	public fr.iolabs.leaf.common.pagination.PaginationResponse<String> listScopes(
			@RequestParam(required = false) Integer limit,
			@RequestParam(required = false) Integer offset) {
		return ListWindow.apply(this.scopeService.listScopes(), limit, offset);
	}

	@CrossOrigin
	@Scope("account:write")
	@MCPInclude(name = "account.addPrivateToken", description = "Crée une clé privée pour le compte connecté")
	@PostMapping("/me/privatetokens")
	public JWT addPrivateToken(@RequestBody PrivateToken privateToken) {
		return this.accountService.addPrivateToken(privateToken);
	}

	@CrossOrigin
	@Scope("account:write")
	@MCPInclude(name = "account.revokePrivateToken", description = "Révoque une clé privée du compte connecté")
	@DeleteMapping("/me/privatetokens/{name}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void revokePrivateToken(@PathVariable String name) {
		this.accountService.revokePrivateToken(name);
	}

	@CrossOrigin
	@Scope("account:write")
	@MCPInclude(name = "account.changeUsername", description = "Change le nom d'utilisateur du compte connecté")
	@PostMapping("/me/username")
	public LeafAccount changeName(@RequestBody String newName) {
		return this.accountService.changeName(newName);
	}

	@CrossOrigin
	@Scope("account:write")
	@MCPInclude(name = "account.updateProfile", description = "Met à jour le profil du compte connecté")
	@PostMapping("/me/profile")
	public LeafAccount updateProfile(@RequestBody LeafAccountProfile profile) {
		if (!profile.isValid()) {
			throw new fr.iolabs.leaf.common.errors.ValidationException(
					java.util.List.of(new fr.iolabs.leaf.common.errors.ProblemFieldError("phoneNumber", "INVALID_VALUE",
							"Phone number must use the international format")));
		}
		return this.accountService.updateProfile(profile);
	}

	@CrossOrigin
	@Scope("account:write")
	@MCPInclude(name = "account.changeAvatar", description = "Change l'URL de l'avatar du compte connecté")
	@PostMapping("/me/avatar")
	public LeafAccount changeAvatarUrl(@RequestBody String newAvatarUrl) {
		return this.accountService.changeAvatarUrl(newAvatarUrl);
	}

	@CrossOrigin
	@Scope("account:write")
	@MCPInclude(name = "account.acceptLegalNotice", description = "Enregistre l'acceptation des mentions légales")
	@PostMapping("/me/legal-notice")
	public LeafAccount acceptLegalNotice() {
		return this.accountService.acceptLegalNotice();
	}

	@CrossOrigin
	@Scope("account:write")
	@MCPInclude(name = "account.verify", description = "Vérifie le compte connecté")
	@PostMapping("/me/verification")
	public LeafAccount accountVerification(@RequestBody AccountVerification accountVerification) {
		return this.accountService.accountVerification(accountVerification);
	}

	@CrossOrigin
	@Scope("account:write")
	@MCPInclude(name = "account.sendEmailVerification", description = "Envoie le code de vérification e-mail")
	@PostMapping("/me/verification/email/send")
	public LeafAccount sendEmailVerificationCode() {
		return this.accountService.sendEmailVerificationCode();
	}

	@CrossOrigin
	@PermitAll
	@MCPInclude(name = "account.sendResetPasswordKey", description = "Envoie la clé de réinitialisation du mot de passe")
	@PostMapping("/sendresetpasswordkey")
	public ResponseEntity<Void> sendResetPasswordKey(@RequestBody String email) {
		if(email != null) {
			this.accountService.sendResetPasswordKey(email.toLowerCase(), false);
		} else {
			throw new UnauthorizedException();
		}
		return ResponseEntity.noContent().build();
	}

	@CrossOrigin
	@PermitAll
	@MCPInclude(name = "account.resetPassword", description = "Réinitialise le mot de passe")
	@PostMapping("/resetPassword")
	public JWT resetPassword(@RequestBody ResetPasswordAction resetPasswordAction) {
		return new JWT(this.accountService.resetPassword(resetPasswordAction));
	}

	@CrossOrigin
	@PermitAll
	@MCPInclude(name = "account.unsubscribeMailings", description = "Désabonne un compte des e-mails")
	@PostMapping("/mailings/unsubscription")
	public ResponseEntity<Void> unsubscribeFromEmail(@RequestBody MailingUnsubscriptionAction resetPasswordAction) {
		this.accountService.unsubscribeFromEmail(resetPasswordAction);
		return ResponseEntity.noContent().build();
	}

	@CrossOrigin
	@PermitAll
	@MCPInclude(name = "account.emailExists", description = "Indique si un e-mail est déjà associé à un compte")
	@GetMapping("/email")
	public ResponseEntity<Void> checkIfEmailExists(@RequestParam("email") String email) {
		if (email == null || email.equals("")) {
			throw new BadRequestException("Email must not be null or blank");
		}
		boolean exists = accountService.isEmailAssociated(email.toLowerCase());
		if (!exists) {
			throw new NotFoundException("No account is associated with this email");
		}
		return ResponseEntity.noContent().build();
	}

	@CrossOrigin
	@AdminOnly
	@Scope("admin:account:write")
	@MCPInclude(name = "account.updateGenericData", description = "Met à jour les données génériques d'un compte")
	@PostMapping("/{accountId}/genericData")
	public LeafAccount updateGenericData(@PathVariable String accountId, @RequestBody Map<String, String> genericData) {
		Optional<LeafAccount> optAccount = this.accountRepository.findById(accountId);
		if (optAccount.isEmpty()) {
			throw new NotFoundException("No existing account with id=" + accountId);
		}
		LeafAccount account = optAccount.get();

		if (account.getGenericData() == null) {
			account.setGenericData(new HashMap<>());
		}

		for(Map.Entry<String, String> entry : genericData.entrySet()) {
			account.getGenericData().put(entry.getKey(), entry.getValue());
		}

		return this.accountRepository.save(account);
	}

	@CrossOrigin
	@AdminOnly
	@Scope("admin:account:write")
	@MCPInclude(name = "account.updateFlags", description = "Met à jour les flags d'un compte")
	@PostMapping("/{accountId}/flags")
	public LeafAccount updateFlags(@PathVariable String accountId, @RequestBody List<String> flags) {
		Optional<LeafAccount> optAccount = this.accountRepository.findById(accountId);
		if (optAccount.isEmpty()) {
			throw new NotFoundException("No existing account with id=" + accountId);
		}
		LeafAccount account = optAccount.get();
		account.setFlags(flags == null ? List.of() : flags);
		return this.accountRepository.save(account);
	}
}