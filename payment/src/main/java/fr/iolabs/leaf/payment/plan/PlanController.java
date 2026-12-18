package fr.iolabs.leaf.payment.plan;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import javax.annotation.security.PermitAll;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import fr.iolabs.leaf.common.annotations.AdminOnly;
import fr.iolabs.leaf.common.annotations.MCPInclude;
import fr.iolabs.leaf.common.annotations.Scope;
import fr.iolabs.leaf.common.pagination.ListWindow;
import fr.iolabs.leaf.common.errors.NotFoundException;
import fr.iolabs.leaf.organization.LeafOrganizationRepository;
import fr.iolabs.leaf.organization.model.LeafOrganization;
import fr.iolabs.leaf.payment.models.PaymentMethodCheckout;
import fr.iolabs.leaf.payment.plan.models.LeafPaymentPlan;
import fr.iolabs.leaf.payment.plan.models.LeafPaymentPlanFeature;
import fr.iolabs.leaf.payment.plan.models.LeafPaymentPlanInfo;
import fr.iolabs.leaf.payment.plan.models.LeafPaymentPlanTierSelection;

@RestController
@RequestMapping("/api/payment/plans")
public class PlanController {
	@Autowired
	private PlanService planService;
	@Autowired
	private LeafOrganizationRepository organizationRepository;

	@PermitAll
	@CrossOrigin
	@MCPInclude(name = "payment.plans", description = "Liste les plans de paiement disponibles")
	@GetMapping
	public fr.iolabs.leaf.common.pagination.PaginationResponse<LeafPaymentPlan> fetchPlans(
			@RequestParam(required = false) Integer limit,
			@RequestParam(required = false) Integer offset) {
		return ListWindow.apply(
				this.planService.fetchPlans().stream().filter((plan) -> plan.isAvailable()).map(plan -> plan.clone()).collect(Collectors.toList()),
				limit,
				offset);
	}

	@AdminOnly
	@CrossOrigin
	@Scope("admin:payment:read")
	@MCPInclude(name = "payment.allPlans", description = "Liste tous les plans de paiement")
	@GetMapping("/all")
	public fr.iolabs.leaf.common.pagination.PaginationResponse<LeafPaymentPlan> fetchAllPlans(
			@RequestParam(required = false) Integer limit,
			@RequestParam(required = false) Integer offset) {
		return ListWindow.apply(this.planService.fetchPlans(), limit, offset);
	}

	@CrossOrigin
	@Scope("payment:write")
	@MCPInclude(name = "payment.selectPlan", description = "Sélectionne un plan de paiement")
	@PostMapping("/selected")
	public LeafPaymentPlan selectPlan(@RequestBody() LeafPaymentPlan selectedPlan) {
		return this.planService.selectPlan(selectedPlan);
	}

	@CrossOrigin
	@AdminOnly
	@Scope("admin:payment:write")
	@MCPInclude(name = "payment.selectPlanForTier", description = "Sélectionne un plan de paiement pour une organisation")
	@PostMapping("/tier-selection")
	public LeafPaymentPlan selectPlanForTier(@RequestBody() LeafPaymentPlanTierSelection paymentPlanTierSelection) {
		Optional<LeafOrganization> optOrganization = organizationRepository.findById(paymentPlanTierSelection.getOrganizationId());
		if (optOrganization.isEmpty()) {
			throw new NotFoundException("No organization found with ID=" + paymentPlanTierSelection.getOrganizationId());
		}
		return this.planService.selectPlan(paymentPlanTierSelection.getPlanName(), optOrganization.get());
	}

	@CrossOrigin
	@Scope("payment:read")
	@MCPInclude(name = "payment.selectedPlan", description = "Lit le plan de paiement sélectionné")
	@GetMapping("/selected")
	public LeafPaymentPlanInfo getSelectedPlan() {
		return this.planService.getSelectedPlan();
	}

	@CrossOrigin
	@AdminOnly
	@Scope("admin:payment:read")
	@MCPInclude(name = "payment.selectedPlanById", description = "Lit le plan de paiement sélectionné d'un compte ou d'une organisation")
	@GetMapping("/selected/{id}")
	public LeafPaymentPlanInfo getSelectedPlanById(@PathVariable("id") String id) {
		return this.planService.getSelectedPlanById(id);
	}

	@CrossOrigin
	@AdminOnly
	@Scope("admin:payment:write")
	@MCPInclude(name = "payment.updatePlanFeatures", description = "Met à jour les fonctionnalités du plan sélectionné")
	@PostMapping("/selected/{id}/features")
	public LeafPaymentPlan updateSelectedPlanFeaturesById(@PathVariable("id") String id, @RequestBody List<LeafPaymentPlanFeature> updatedFeatures) {
		return this.planService.updateSelectedPlanFeaturesById(id, updatedFeatures);
	}

	@CrossOrigin
	@Scope("payment:write")
	@PostMapping("/paymentmethod")
	public PaymentMethodCheckout checkoutPaymentMethod() {
		return this.planService.checkoutPaymentMethod();
	}
}
