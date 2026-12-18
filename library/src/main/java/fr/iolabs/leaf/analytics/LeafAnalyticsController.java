package fr.iolabs.leaf.analytics;

import java.time.ZonedDateTime;
import java.util.List;
import java.util.stream.Collectors;

import javax.annotation.security.PermitAll;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import fr.iolabs.leaf.analytics.models.LeafAnalyticEvent;
import fr.iolabs.leaf.common.annotations.MCPInclude;
import fr.iolabs.leaf.common.pagination.ListWindow;
import fr.iolabs.leaf.common.pagination.PaginationResponse;

@RestController
@RequestMapping("/api/analytics")
public class LeafAnalyticsController {

	@Autowired
	private LeafAnalyticsRepository analyticsRepository;

	@CrossOrigin
	@PermitAll
	@MCPInclude(name = "analytics.insert", description = "Enregistre des événements d'analytics")
	@PostMapping()
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void insertAnalytics(@RequestBody List<LeafAnalyticEvent> events) {
		ZonedDateTime now = ZonedDateTime.now(java.time.ZoneOffset.UTC);

		List<LeafAnalyticEvent> eventsToSave = events.stream().filter(LeafAnalyticEvent::isValid).map(event -> {
			if (event.getCreationDate() == null) {
				event.setCreationDate(now);
			}
			return event;
		}).collect(Collectors.toList());

		this.analyticsRepository.saveAll(eventsToSave);
	}

	@CrossOrigin
	@PermitAll
	@MCPInclude(name = "analytics.list", description = "Liste les événements d'analytics d'un compte")
	@GetMapping()
	public PaginationResponse<LeafAnalyticEvent> getAnalyticsByAccountId(
			@RequestParam(value = "accountId", required = false) String accountId,
			@RequestParam(required = false) Integer limit,
			@RequestParam(required = false) Integer offset) {
		List<LeafAnalyticEvent> filteredEvents = this.analyticsRepository.findAll().stream()
				.filter(event -> event.getAccountId().equals(accountId))
				.collect(Collectors.toList());
		return ListWindow.apply(filteredEvents, limit, offset);
	}
}
