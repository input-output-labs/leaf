package fr.iolabs.leaf.taskscheduling;

import java.util.Optional;

import javax.annotation.Resource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import fr.iolabs.leaf.LeafContext;
import fr.iolabs.leaf.common.annotations.AdminOnly;
import fr.iolabs.leaf.common.annotations.MCPInclude;
import fr.iolabs.leaf.common.annotations.Scope;
import fr.iolabs.leaf.common.errors.NotFoundException;

@RestController
@RequestMapping("/api/tasks")
public class LeafScheduledTaskController {

	@Resource(name = "coreContext")
	private LeafContext coreContext;

	@Autowired
	private LeafScheduledTaskRepository scheduledTaskRepository;

	@Autowired
	private LeafScheduledTaskService scheduledTaskService;
	
	@CrossOrigin
	@AdminOnly
	@Scope("admin:tasks:read")
	@MCPInclude(name = "tasks.get", description = "Lit une tâche planifiée")
	@GetMapping("/{id}")
	public LeafScheduledTask findTaskById(@PathVariable String id) {
		Optional<LeafScheduledTask> optTask = this.scheduledTaskRepository.findById(id);
		if (optTask.isEmpty()) {
			throw new NotFoundException("No task with id " + id);
		}
		return optTask.get();
	}

	@CrossOrigin
	@AdminOnly
	@Scope("admin:tasks:write")
	@MCPInclude(name = "tasks.execute", description = "Exécute une tâche planifiée")
	@PostMapping("/{id}/execute")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void executeTaskById(@PathVariable String id) {
		Optional<LeafScheduledTask> optTask = this.scheduledTaskRepository.findById(id);
		if (optTask.isEmpty()) {
			throw new NotFoundException("No task with id " + id);
		}
		this.scheduledTaskService.executeTask(optTask.get());
	}

	@CrossOrigin
	@AdminOnly
	@Scope("admin:tasks:write")
	@MCPInclude(name = "tasks.trigger", description = "Déclenche les tâches planifiées dues")
	@PostMapping("/trigger")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void trigger() {
		this.scheduledTaskService.findAndExecuteScheduledTasks();
	}

}
