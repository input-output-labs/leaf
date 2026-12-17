package fr.iolabs.leaf.odoo;

import fr.iolabs.leaf.common.ResourceResponses;
import fr.iolabs.leaf.common.pagination.ListWindow;
import fr.iolabs.leaf.common.annotations.Scope;
import fr.iolabs.leaf.common.errors.NotFoundException;
import fr.iolabs.leaf.odoo.contact.OdooContact;
import fr.iolabs.leaf.odoo.contact.OdooContactService;
import fr.iolabs.leaf.odoo.contact.OdooCreateContactRequest;
import fr.iolabs.leaf.odoo.opportunity.OdooOpportunity;
import fr.iolabs.leaf.odoo.opportunity.OdooOpportunityService;
import fr.iolabs.leaf.odoo.invoice.OdooInvoice;
import fr.iolabs.leaf.odoo.invoice.OdooInvoiceService;
import fr.iolabs.leaf.odoo.product.OdooProduct;
import fr.iolabs.leaf.odoo.product.OdooProductQueryService;
import fr.iolabs.leaf.odoo.product.OdooProductStock;
import fr.iolabs.leaf.odoo.product.OdooProductStockRequest;
import fr.iolabs.leaf.odoo.product.OdooStockQueryService;
import fr.iolabs.leaf.odoo.quote.OdooCreateQuoteRequest;
import fr.iolabs.leaf.odoo.quote.OdooQuote;
import fr.iolabs.leaf.odoo.quote.OdooQuoteService;
import java.time.ZonedDateTime;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/odoo")
public class LeafOdooController {

	@Autowired
	private OdooCredentialsResolver odooCredentialsResolver;

	@Autowired
	private OdooContactService odooContactService;

	@Autowired
	private OdooOpportunityService odooOpportunityService;

	@Autowired
	private OdooQuoteService odooQuoteService;

	@Autowired
	private OdooInvoiceService odooInvoiceService;

	@Autowired
	private OdooProductQueryService odooProductQueryService;

	@Autowired
	private OdooStockQueryService odooStockQueryService;

	@CrossOrigin
	@Scope("odoo:read")
	@GetMapping("/contacts")
	public List<OdooContact> listContacts(
		@RequestParam(name = "limit", required = false) Integer limit,
		@RequestParam(name = "q", required = false) String query
	) {
		OdooCredentials credentials = this.odooCredentialsResolver.resolveForApi();
		return this.odooContactService.listContacts(credentials, limit, query);
	}

	@CrossOrigin
	@Scope("odoo:write")
	@PostMapping("/contacts")
	public ResponseEntity<OdooContact> createContact(@RequestBody OdooCreateContactRequest request) {
		OdooCredentials credentials = this.odooCredentialsResolver.resolveForApi();
		OdooContact contact = this.odooContactService.createContact(credentials, request);
		return ResourceResponses.created(contact.getId(), contact);
	}

	@CrossOrigin
	@Scope("odoo:read")
	@GetMapping("/contacts/{id}")
	public OdooContact getContact(@PathVariable("id") String id) {
		OdooCredentials credentials = this.odooCredentialsResolver.resolveForApi();
		OdooContact contact = this.odooContactService.getContactById(credentials, id);
		if (contact == null) {
			throw new NotFoundException("Odoo contact not found: " + id);
		}
		return contact;
	}

	@CrossOrigin
	@Scope("odoo:read")
	@GetMapping("/opportunities")
	public List<OdooOpportunity> listOpportunities(
		@RequestParam(name = "limit", required = false) Integer limit,
		@RequestParam(name = "offset", required = false) Integer offset
	) {
		OdooCredentials credentials = this.odooCredentialsResolver.resolveForApi();
		if (offset != null) {
			return this.odooOpportunityService.listOpportunitiesPage(credentials, limit, offset);
		}
		return this.odooOpportunityService.listOpportunities(credentials, limit);
	}

	@CrossOrigin
	@Scope("odoo:read")
	@GetMapping("/products")
	public List<OdooProduct> listProducts(@RequestParam(name = "limit", required = false) Integer limit) {
		OdooCredentials credentials = this.odooCredentialsResolver.resolveForApi();
		return this.odooProductQueryService.listProducts(credentials, limit);
	}

	@CrossOrigin
	@Scope("odoo:read")
	@PostMapping("/products/stock")
	public List<OdooProductStock> readProductStock(@RequestBody OdooProductStockRequest request) {
		List<Integer> productIds = request != null ? request.getProductIds() : List.of();
		return this.odooStockQueryService.findByProductIds(productIds);
	}

	@CrossOrigin
	@Scope("odoo:write")
	@PostMapping("/quotes")
	public ResponseEntity<OdooQuote> createQuote(@RequestBody OdooCreateQuoteRequest request) {
		OdooCredentials credentials = this.odooCredentialsResolver.resolveForApi();
		OdooQuote quote = this.odooQuoteService.createQuote(credentials, request);
		return ResourceResponses.created(quote.getId(), quote);
	}

	@CrossOrigin
	@Scope("odoo:read")
	@GetMapping("/quotes/signed")
	public List<OdooQuote> listQuotesSignedBetween(
		@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) ZonedDateTime from,
		@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) ZonedDateTime to,
		@RequestParam(name = "limit", required = false) Integer limit,
		@RequestParam(name = "offset", required = false) Integer offset
	) {
		OdooCredentials credentials = this.odooCredentialsResolver.resolveForApi();
		return ListWindow.apply(this.odooQuoteService.listQuotesSignedBetween(credentials, from, to), limit, offset);
	}

	@CrossOrigin
	@Scope("odoo:read")
	@GetMapping("/quotes/{id}")
	public OdooQuote getQuoteById(@PathVariable("id") int id) {
		OdooCredentials credentials = this.odooCredentialsResolver.resolveForApi();
		return this.odooQuoteService.getQuoteById(credentials, id);
	}

	@CrossOrigin
	@Scope("odoo:read")
	@GetMapping("/invoices/{id}")
	public OdooInvoice getInvoiceById(@PathVariable("id") int id) {
		OdooCredentials credentials = this.odooCredentialsResolver.resolveForApi();
		return this.odooInvoiceService.getInvoiceById(credentials, id);
	}

	@CrossOrigin
	@Scope("odoo:read")
	@GetMapping("/invoices/paid")
	public List<OdooInvoice> listInvoicesPaidBetween(
		@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) ZonedDateTime from,
		@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) ZonedDateTime to,
		@RequestParam(name = "limit", required = false) Integer limit,
		@RequestParam(name = "offset", required = false) Integer offset
	) {
		OdooCredentials credentials = this.odooCredentialsResolver.resolveForApi();
		return ListWindow.apply(this.odooInvoiceService.listInvoicesPaidBetween(credentials, from, to), limit, offset);
	}

	@CrossOrigin
	@Scope("odoo:read")
	@GetMapping("/invoices/unpaid")
	public List<OdooInvoice> listInvoicesUnpaidDuringPeriod(
		@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) ZonedDateTime from,
		@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) ZonedDateTime to,
		@RequestParam(name = "limit", required = false) Integer limit,
		@RequestParam(name = "offset", required = false) Integer offset
	) {
		OdooCredentials credentials = this.odooCredentialsResolver.resolveForApi();
		return ListWindow.apply(
			this.odooInvoiceService.listInvoicesUnpaidDuringPeriod(credentials, from, to),
			limit,
			offset
		);
	}
}
