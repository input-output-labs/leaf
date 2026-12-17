package fr.iolabs.leaf.payment.invoices;

import java.util.List;

import javax.annotation.security.PermitAll;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import fr.iolabs.leaf.common.errors.BadRequestException;
import fr.iolabs.leaf.common.pagination.ListWindow;
import fr.iolabs.leaf.payment.models.LeafInvoice;
import fr.iolabs.leaf.payment.plan.PlanService;

@RestController
@RequestMapping("/api/payment/invoices")
public class InvoicesController {
	@Autowired
	private PlanService planService;
	@Autowired
	private InvoicesService invoicesService;

	@PermitAll
	@CrossOrigin
	@GetMapping
	public fr.iolabs.leaf.common.pagination.PaginationResponse<LeafInvoice> fetchInvoices(
			@RequestParam String type,
			@RequestParam(required = false) Integer limit,
			@RequestParam(required = false) Integer offset) {
		switch (type) {
		case "plan":
			return ListWindow.apply(this.planService.fetchInvoices(), limit, offset);
		case "organization":
			return ListWindow.apply(this.invoicesService.fetchMyOrganizationInvoices(), limit, offset);
		case "account":
			return ListWindow.apply(this.invoicesService.fetchMyInvoices(), limit, offset);
		default:
			throw new BadRequestException("Invalid invoices type: " + type);
		}
	}
}
