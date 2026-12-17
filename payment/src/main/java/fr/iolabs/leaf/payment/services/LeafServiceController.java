package fr.iolabs.leaf.payment.services;

import java.util.List;
import java.util.Optional;

import javax.annotation.Resource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import fr.iolabs.leaf.LeafContext;
import fr.iolabs.leaf.common.ResourceResponses;
import fr.iolabs.leaf.common.pagination.ListWindow;
import fr.iolabs.leaf.common.pagination.PaginationResponse;
import fr.iolabs.leaf.common.annotations.AdminOnly;
import fr.iolabs.leaf.common.annotations.Scope;
import fr.iolabs.leaf.common.annotations.MandatoryOrganization;
import fr.iolabs.leaf.common.errors.NotFoundException;
import fr.iolabs.leaf.common.errors.OperationNotAllowedException;
import fr.iolabs.leaf.organization.LeafOrganizationRepository;
import fr.iolabs.leaf.organization.LeafOrganizationService;
import fr.iolabs.leaf.organization.model.LeafOrganization;
import fr.iolabs.leaf.payment.plan.config.PlanAttachment;

@RestController
@RequestMapping("/api/payment/services")
public class LeafServiceController {

    @Resource(name = "coreContext")
    private LeafContext coreContext;

    @Autowired
    private LeafServiceService leafServiceService;
    
    @Autowired
    private LeafOrganizationService leafOrganizationService;
    
    @Autowired
    private LeafOrganizationRepository leafOrganizationRepository;

    /**
     * Create a new service
     */
    @AdminOnly
    @CrossOrigin
    @Scope("admin:payment:write")
    @PostMapping
    public ResponseEntity<LeafService> createService(@RequestBody LeafService leafService) {
        LeafService saved = leafServiceService.createService(leafService);
        return ResourceResponses.created(saved.getId(), saved);
    }
    
    @CrossOrigin
    @Scope("payment:read")
    @GetMapping("/options")
    public fr.iolabs.leaf.common.pagination.PaginationResponse<LeafService> listAvailableServices(
            @RequestParam(required = false) Integer limit,
            @RequestParam(required = false) Integer offset) {
        return ListWindow.apply(leafServiceService.fetchAvailableServices(), limit, offset);
    }

    /**
     * Get a service by ID
     */
    @AdminOnly
    @CrossOrigin
    @Scope("admin:payment:read")
    @GetMapping("/{id}")
    public LeafService getServiceById(@PathVariable String id) {
        return leafServiceService.getServiceById(id);
    }

    /**
     * Update a service
     */
    @AdminOnly
    @CrossOrigin
    @Scope("admin:payment:write")
    @PatchMapping("/{id}")
    public LeafService updateService(@PathVariable String id, @RequestBody LeafService updatedService) {
        return leafServiceService.updateService(id, updatedService);
    }

    /**
     * Delete a service
     */
    @AdminOnly
    @CrossOrigin
    @Scope("admin:payment:write")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteService(@PathVariable String id) {
        leafServiceService.deleteService(id);
    }

    /**
     * Get all services for a specific organization
     */
    @CrossOrigin
    @Scope("payment:read")
    @GetMapping("/organization/{organizationId}")
    public fr.iolabs.leaf.common.pagination.PaginationResponse<LeafService> getServicesByOrganization(
            @PathVariable String organizationId,
            @RequestParam(required = false) Integer limit,
            @RequestParam(required = false) Integer offset) {
    	Optional<LeafOrganization> optOrganization = this.leafOrganizationRepository.findById(organizationId);
    	if (optOrganization.isEmpty()) {
    		throw new NotFoundException("No organization with id " + organizationId);
    	}
    	
    	LeafOrganization organization = optOrganization.get();
    	if (!this.leafOrganizationService.isMemberOfOrganization(organization)) {
    		throw new OperationNotAllowedException("Not allowed to perform this operation");
    	}
    	
        return ListWindow.apply(
                leafServiceService.getServicesByAttachment(PlanAttachment.ORGANIZATION, organizationId),
                limit,
                offset);
    }

    /**
     * Get all services for the current user's organization
     */
    @CrossOrigin
    @MandatoryOrganization
    @Scope("payment:read")
    @GetMapping("/my-organization")
    public fr.iolabs.leaf.common.pagination.PaginationResponse<LeafService> getMyOrganizationServices(
            @RequestParam(required = false) Integer limit,
            @RequestParam(required = false) Integer offset) {
        return ListWindow.apply(
                leafServiceService.getServicesByAttachment(PlanAttachment.ORGANIZATION, coreContext.getOrganization().getId()),
                limit,
                offset);
    }

    /**
     * Get all services for the current user
     */
    @CrossOrigin
    @Scope("payment:read")
    @GetMapping("/my-account")
    public fr.iolabs.leaf.common.pagination.PaginationResponse<LeafService> getMyAccountServices(
            @RequestParam(required = false) Integer limit,
            @RequestParam(required = false) Integer offset) {
        return ListWindow.apply(
                leafServiceService.getServicesByAttachment(PlanAttachment.USER, coreContext.getAccount().getId()),
                limit,
                offset);
    }

    /**
     * Get services by key and attachment type
     */
    @AdminOnly
    @CrossOrigin
    @Scope("admin:payment:read")
    @GetMapping("/search")
    public fr.iolabs.leaf.common.pagination.PaginationResponse<LeafService> getServicesByKeyAndAttachment(
            @RequestParam String key,
            @RequestParam PlanAttachment attachmentType,
            @RequestParam String attachedTo,
            @RequestParam(required = false) Integer limit,
            @RequestParam(required = false) Integer offset) {
        return ListWindow.apply(
                leafServiceService.getServicesByKeyAndAttachment(key, attachmentType, attachedTo),
                limit,
                offset);
    }

    /**
     * Get all services (admin only)
     */
    @AdminOnly
    @CrossOrigin
    @Scope("admin:payment:read")
    @GetMapping
    public fr.iolabs.leaf.common.pagination.PaginationResponse<LeafService> getAllServices(
            @RequestParam(required = false) Integer limit,
            @RequestParam(required = false) Integer offset) {
        return ListWindow.apply(leafServiceService.getAllServices(), limit, offset);
    }
}
