package fr.iolabs.leaf.notifications;

import java.util.Comparator;
import java.util.List;

import javax.annotation.Resource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import fr.iolabs.leaf.LeafContext;
import fr.iolabs.leaf.common.annotations.MCPInclude;
import fr.iolabs.leaf.common.annotations.Scope;
import fr.iolabs.leaf.common.pagination.ListWindow;
import fr.iolabs.leaf.common.pagination.PaginationRequest;
import fr.iolabs.leaf.common.pagination.PaginationResponse;

@RestController
@RequestMapping("/api/notifications")
public class LeafNotificationController {

	@Resource(name = "coreContext")
	private LeafContext coreContext;

	@Autowired
	private LeafNotificationRepository notificationRepository;

	@CrossOrigin
	@Scope("account:read")
	@MCPInclude(name = "notifications.mine", description = "Liste les notifications du compte connecté")
	@GetMapping("/mine")
	public PaginationResponse<LeafNotification> listMyNotifications(
			@RequestParam(required = false) Integer limit,
			@RequestParam(required = false) Integer offset) {
		List<LeafNotification> notifications = this.notificationRepository
				.findUINotificationPerAccountAndStatus(coreContext.getAccount().getId(),
						new String[] { LeafNotificationChannelSendingStatus.CREATED.toString(),
								LeafNotificationChannelSendingStatus.UI_SEEN.toString() })
				.stream()
				.sorted(Comparator.comparing(LeafNotification::getCreationDate).reversed())
				.toList();
		return ListWindow.apply(notifications, limit, offset);
	}

	@CrossOrigin
	@Scope("account:write")
	@MCPInclude(name = "notifications.markSeen", description = "Marque des notifications comme vues")
	@PostMapping("/seen")
	public PaginationResponse<LeafNotification> setNotificationsAsSeen(@RequestBody List<String> ids) {
		Iterable<LeafNotification> existingNotifications = this.notificationRepository.findAllById(ids);
		for (LeafNotification existingNotification : existingNotifications) {
			if (coreContext.getAccount().getId().equals(existingNotification.getTargetAccountId())) {
				existingNotification.getChannelSendingStatus().put(LeafNotificationChannel.UI,
						LeafNotificationChannelSendingStatus.UI_SEEN);
			}
		}
		List<LeafNotification> saved = this.notificationRepository.saveAll(existingNotifications);
		int limit = Math.min(Math.max(saved.size(), 1), PaginationRequest.MAX_LIMIT);
		return ListWindow.apply(saved, limit, null);
	}

}
