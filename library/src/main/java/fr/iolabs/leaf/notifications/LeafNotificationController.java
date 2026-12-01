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
import org.springframework.web.bind.annotation.RestController;

import fr.iolabs.leaf.LeafContext;
import fr.iolabs.leaf.common.annotations.Scope;

@RestController
@RequestMapping("/api/notifications")
public class LeafNotificationController {
	private static final long MAX_NOTIFICATION_RETURNED = 50; 

	@Resource(name = "coreContext")
	private LeafContext coreContext;

	@Autowired
	private LeafNotificationRepository notificationRepository;

	@CrossOrigin
	@Scope("account:read")
	@GetMapping("/mine")
	public List<LeafNotification> listMyNotifications() {
		return this.notificationRepository.findUINotificationPerAccountAndStatus(coreContext.getAccount().getId(),
				new String[] { LeafNotificationChannelSendingStatus.CREATED.toString(),
						LeafNotificationChannelSendingStatus.UI_SEEN.toString() })
				.stream()
				.sorted(Comparator.comparing(LeafNotification::getCreationDate).reversed())
				.limit(MAX_NOTIFICATION_RETURNED)
				.toList();
	}

	@CrossOrigin
	@Scope("account:write")
	@PostMapping("/seen")
	public List<LeafNotification> setNotificationsAsSeen(@RequestBody List<String> ids) {
		Iterable<LeafNotification> existingNotifications = this.notificationRepository.findAllById(ids);
		for (LeafNotification existingNotification : existingNotifications) {
			if (coreContext.getAccount().getId().equals(existingNotification.getTargetAccountId())) {
				existingNotification.getChannelSendingStatus().put(LeafNotificationChannel.UI,
						LeafNotificationChannelSendingStatus.UI_SEEN);
			}
		}
		return this.notificationRepository.saveAll(existingNotifications);
	}

}
