package fr.iolabs.leaf.redirect.redirection;

import fr.iolabs.leaf.LeafContext;
import fr.iolabs.leaf.common.ResourceResponses;
import fr.iolabs.leaf.common.pagination.ListWindow;
import fr.iolabs.leaf.common.annotations.AdminOnly;
import fr.iolabs.leaf.common.annotations.MCPInclude;
import fr.iolabs.leaf.common.annotations.Scope;
import fr.iolabs.leaf.common.errors.BadRequestException;
import fr.iolabs.leaf.common.errors.NotFoundException;
import fr.iolabs.leaf.common.errors.ProblemFieldError;
import fr.iolabs.leaf.common.errors.ValidationException;
import org.apache.logging.log4j.util.Strings;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.annotation.security.PermitAll;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping(path = "/api/redirections")
public class LeafRedirectController {

	@Resource(name = "coreContext")
	private LeafContext coreContext;

	@Autowired
	private LeafRedirectionRepository redirectionRepository;

	@Autowired
	private LeafRedirectionCreationBatchRepository redirectionCreationBatchRepository;

	@CrossOrigin
	@AdminOnly
	@Scope("admin:redirection:read")
	@MCPInclude(name = "redirections.batches", description = "Liste les lots de redirections")
	@GetMapping("/batches")
	public fr.iolabs.leaf.common.pagination.PaginationResponse<LeafRedirectionCreationBatch> listAllRedirectionCreationBatches(
			@RequestParam(required = false) Integer limit,
			@RequestParam(required = false) Integer offset) {
		return ListWindow.apply(this.redirectionCreationBatchRepository.findAll(), limit, offset);
	}

	@CrossOrigin
	@AdminOnly
	@Scope("admin:redirection:read")
	@MCPInclude(name = "redirections.batch", description = "Lit un lot de redirections")
	@GetMapping(path = "/batches/{id}")
	public LeafRedirectionCreationBatch findRedirectionCreationBatchById(@PathVariable String id) {
		Optional<LeafRedirectionCreationBatch> redirectionCreationBatch = this.redirectionCreationBatchRepository
				.findById(id);
		if (!redirectionCreationBatch.isPresent()) {
			throw new NotFoundException();
		}
		return redirectionCreationBatch.get();
	}

	@CrossOrigin
	@AdminOnly
	@Scope("admin:redirection:write")
	@MCPInclude(name = "redirections.createBatch", description = "Crée un lot de redirections")
	@PostMapping("/batches")
	public ResponseEntity<LeafRedirectionCreationBatch> createRedirects(
			@RequestBody LeafRedirectionCreationBatch redirectionCreationBatch) {
		java.util.List<ProblemFieldError> errors = new java.util.ArrayList<>();
		if (Strings.isBlank(redirectionCreationBatch.getComment())) {
			errors.add(new ProblemFieldError("comment", "REQUIRED", "Batch must contain a comment"));
		}
		if (redirectionCreationBatch.getSize() <= 0) {
			errors.add(new ProblemFieldError("size", "INVALID_VALUE", "Batch must contain a positive non-null size"));
		}
		if (!errors.isEmpty()) {
			throw new ValidationException(errors);
		}
		LeafRedirectionCreationBatch previousBatch = this.redirectionCreationBatchRepository
				.findFirstByOrderByEndAtDesc();
		long lastId = previousBatch != null ? previousBatch.getEndAt() : 0;

		long startAt = lastId + 1;
		long endAt = startAt + redirectionCreationBatch.getSize() - 1;

		redirectionCreationBatch.setStartAt(startAt);
		redirectionCreationBatch.setEndAt(endAt);

		redirectionCreationBatch.setCreatorId(this.coreContext.getAccount().getId());

		redirectionCreationBatch.getMetadata();

		LeafRedirectionCreationBatch savedBatch = this.redirectionCreationBatchRepository
				.insert(redirectionCreationBatch);

		List<LeafRedirection> redirections = new ArrayList<>();
		for (long redirectionId = startAt; redirectionId <= endAt; redirectionId++) {
			LeafRedirection redirection = new LeafRedirection();
			redirection.setId(redirectionId);
			redirection.setCreationBatchId(savedBatch.getId());
			redirections.add(redirection);
		}
		this.redirectionRepository.saveAll(redirections);

		return ResourceResponses.created(savedBatch.getId(), savedBatch);
	}

	@CrossOrigin
	@AdminOnly
	@Scope("admin:redirection:read")
	@MCPInclude(name = "redirections.list", description = "Liste les redirections d'un lot")
	@GetMapping
	public fr.iolabs.leaf.common.pagination.PaginationResponse<LeafRedirection> listAllRedirections(
			@RequestParam(name = "batchId", required = true) String batchId,
			@RequestParam(required = false) Integer limit,
			@RequestParam(required = false) Integer offset) {
		return ListWindow.apply(this.redirectionRepository.findAllByCreationBatchId(batchId), limit, offset);
	}

	@CrossOrigin
	@PermitAll
	@MCPInclude(name = "redirections.get", description = "Lit une redirection")
	@GetMapping("/{redirectionId}")
	public LeafRedirection findById(@PathVariable(name = "redirectionId") String redirectionId,
			@RequestParam(name = "hex", defaultValue = "true") boolean hex) {
		Long id = null;
		if (hex) {
			if (redirectionId.matches("^[0-9a-fA-F]+$")) {
				id = Long.parseLong(redirectionId, 16);
			}
		} else {
			if (redirectionId.matches("^[0-9]+$")) {
				id = Long.parseLong(redirectionId, 10);
			}
		}
		if (id == null) {
			throw new BadRequestException("Invalid id format: " + redirectionId);
		}
		Optional<LeafRedirection> optRedirection = this.redirectionRepository.findById(id);
		if (optRedirection.isEmpty()) {
			throw new NotFoundException("No redirection with id: " + id);
		}
		return optRedirection.get();
	}

	@CrossOrigin
	@AdminOnly
	@Scope("admin:redirection:write")
	@MCPInclude(name = "redirections.update", description = "Met à jour une redirection")
	@PatchMapping("/{redirectionId}")
	public LeafRedirection updateById(@PathVariable(name = "redirectionId") String redirectionId,
			@RequestParam(name = "hex", defaultValue = "true") boolean hex, @RequestBody LeafRedirection updates) {
		LeafRedirection redirection = this.findById(redirectionId, hex);
		redirection.setRedirectUrl(updates.getRedirectUrl());
		return this.redirectionRepository.save(redirection);
	}

}
