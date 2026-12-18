package fr.iolabs.leaf.eligibilities;

import java.util.Map;

import javax.annotation.security.PermitAll;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import fr.iolabs.leaf.common.annotations.MCPInclude;

@RestController
@RequestMapping("/api/eligibilities")
public class LeafEligibilitiesController {

	@Autowired
	private LeafEligibilitiesService eligibilitiesService;

	@PermitAll
	@CrossOrigin
	@MCPInclude(name = "eligibilities.list", description = "Liste les éligibilités du compte connecté")
	@GetMapping
	public Map<String, LeafEligibility> list() {
		return this.eligibilitiesService.getEligibilities();
	}
}
