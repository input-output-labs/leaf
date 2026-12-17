package fr.iolabs.leaf.authentication.read;

import java.util.List;

import javax.annotation.Resource;

import fr.iolabs.leaf.authentication.LeafAccountRepository;
import fr.iolabs.leaf.authentication.LeafAccountService;
import fr.iolabs.leaf.authentication.model.*;
import fr.iolabs.leaf.authentication.privacy.LeafPrivacyService;
import fr.iolabs.leaf.common.annotations.AdminOnly;
import fr.iolabs.leaf.common.annotations.Scope;
import fr.iolabs.leaf.common.pagination.ListWindow;
import fr.iolabs.leaf.common.pagination.PaginationResponse;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import fr.iolabs.leaf.LeafContext;

@RestController
@RequestMapping("/api/account")
public class LeafAccountReadController {

	@Resource(name = "coreContext")
	private LeafContext coreContext;

	@Autowired
	private LeafAccountRepository accountRepository;

	@Autowired
	private LeafAccountService accountService;

	@Autowired
	private LeafPrivacyService privacyHelper;

	@CrossOrigin
	@GetMapping("/all")
	@AdminOnly
	@Scope("admin:account:read")
	public PaginationResponse<LeafAccount> listUsers(
			@RequestParam(required = false) Integer limit,
			@RequestParam(required = false) Integer offset) {
		List<LeafAccount> accounts = this.accountRepository.findAll();
		return ListWindow.apply(this.privacyHelper.protectAccounts(accounts), limit, offset);
	}

	@CrossOrigin
	@PostMapping("/search")
	@AdminOnly
	@Scope("admin:account:read")
	public PaginationResponse<LeafAccount> searchUsers(@RequestBody AccountSearchCriteria criteria) {
		return this.accountService.search(criteria);
	}

	@CrossOrigin
	@Scope("account:read")
	@GetMapping("/me")
	public LeafAccount getUser() {
		LeafAccount me = this.coreContext.getAccount();
		return this.privacyHelper.protectAccount(me);
	}

	@CrossOrigin
	@AdminOnly
	@Scope("admin:account:read")
	@GetMapping("/autocomplete")
	public PaginationResponse<LeafAccount> autocomplete(@RequestParam("input") String input,
			@RequestParam(required = false) Integer limit,
			@RequestParam(required = false) Integer offset) {
		int resolvedLimit = ListWindow.resolveLimit(limit);
		int resolvedOffset = ListWindow.resolveOffset(offset);
		long total = this.accountRepository.countByUsernameLike(input);
		List<LeafAccount> accounts = this.privacyHelper.protectAccounts(this.accountRepository
				.findByUsernameLike(input, PageRequest.of(0, resolvedOffset + resolvedLimit)));
		if (resolvedOffset >= accounts.size()) {
			return PaginationResponse.of(List.of(), total, resolvedLimit, resolvedOffset);
		}
		int end = Math.min(accounts.size(), resolvedOffset + resolvedLimit);
		return PaginationResponse.of(accounts.subList(resolvedOffset, end), total, resolvedLimit, resolvedOffset);
	}
}