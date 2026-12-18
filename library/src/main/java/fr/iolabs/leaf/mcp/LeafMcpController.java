package fr.iolabs.leaf.mcp;

import javax.servlet.http.HttpServletRequest;

import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import fr.iolabs.leaf.common.annotations.Scope;

@RestController
@RequestMapping("/api/mcp")
public class LeafMcpController {

	private final LeafMcpService mcpService;

	public LeafMcpController(LeafMcpService mcpService) {
		this.mcpService = mcpService;
	}

	@CrossOrigin
	@Scope("mcp:read")
	@GetMapping
	public McpCatalog catalog(@RequestParam(name = "apiKey", required = false) String apiKey,
			HttpServletRequest request) {
		return this.mcpService.catalog(apiKey, request);
	}
}
