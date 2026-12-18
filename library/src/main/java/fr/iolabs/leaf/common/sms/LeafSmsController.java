package fr.iolabs.leaf.common.sms;

import fr.iolabs.leaf.common.ResourceResponses;
import fr.iolabs.leaf.common.pagination.ListWindow;
import fr.iolabs.leaf.common.annotations.AdminOnly;
import fr.iolabs.leaf.common.annotations.MCPInclude;
import fr.iolabs.leaf.common.annotations.Scope;
import fr.iolabs.leaf.common.errors.BadRequestException;
import fr.iolabs.leaf.common.errors.InternalServerErrorException;
import fr.iolabs.leaf.common.errors.NotFoundException;
import fr.iolabs.leaf.common.sms.model.LeafSmsTemplate;
import fr.iolabs.leaf.common.sms.model.SmsRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/messaging")
public class LeafSmsController {

    @Autowired
    private LeafSmsTemplateService smsTemplateService;

    @Autowired
    private LeafSmsTemplateRepository smsTemplateRepository;

    @AdminOnly
    @CrossOrigin
    @Scope("admin:messaging:write")
    @MCPInclude(name = "messaging.renderSmsTemplate", description = "Génère un SMS à partir d'un modèle")
    @PostMapping("/templates/{id}/render")
    public ResponseEntity<String> generateSmsFromTemplate(@PathVariable String id, @RequestBody SmsRequest smsRequest) {
        if (smsRequest == null) {
            throw new BadRequestException("Request missing required data");
        }
        java.util.List<fr.iolabs.leaf.common.errors.ProblemFieldError> errors = new java.util.ArrayList<>();
        if (smsRequest.getLanguage() == null) {
            errors.add(new fr.iolabs.leaf.common.errors.ProblemFieldError("language", "REQUIRED", "Language is required"));
        }
        if (smsRequest.getPayload() == null) {
            errors.add(new fr.iolabs.leaf.common.errors.ProblemFieldError("payload", "REQUIRED", "Payload is required"));
        }
        if (!errors.isEmpty()) {
            throw new fr.iolabs.leaf.common.errors.ValidationException(errors);
        }
        if (!smsTemplateRepository.existsById(id)) {
            throw new NotFoundException("template with ID " + id + " is not found");
        }

        return ResponseEntity.ok(this.smsTemplateService.renderSmsMessage(id, smsRequest.getLanguage().toLowerCase(), smsRequest.getPayload()));
    }

    @AdminOnly
    @CrossOrigin
    @Scope("admin:messaging:read")
    @MCPInclude(name = "messaging.smsTemplates", description = "Liste les modèles de SMS")
    @GetMapping("/templates")
    public ResponseEntity<fr.iolabs.leaf.common.pagination.PaginationResponse<LeafSmsTemplate>> getAllTemplates(
            @RequestParam(required = false) Integer limit,
            @RequestParam(required = false) Integer offset) {
        List<LeafSmsTemplate> templates = this.smsTemplateRepository.findAll();
        return ResponseEntity.ok(ListWindow.apply(templates, limit, offset));
    }

    @AdminOnly
    @CrossOrigin
    @Scope("admin:messaging:read")
    @MCPInclude(name = "messaging.smsTemplate", description = "Lit un modèle de SMS")
    @GetMapping("/templates/{id}")
    public LeafSmsTemplate getTemplateById(@PathVariable String id) {
        return this.smsTemplateRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("template with ID " + id + " is not found"));
    }

    @AdminOnly
    @CrossOrigin
    @Scope("admin:messaging:write")
    @MCPInclude(name = "messaging.createSmsTemplate", description = "Crée un modèle de SMS")
    @PostMapping("/templates")
    public ResponseEntity<LeafSmsTemplate> generateSMSTemplate(@RequestBody LeafSmsTemplate smsTemplate) {
        if (smsTemplate == null) {
            throw new BadRequestException("Request missing required data");
        }
        java.util.List<fr.iolabs.leaf.common.errors.ProblemFieldError> errors = new java.util.ArrayList<>();
        if (smsTemplate.getId() == null) {
            errors.add(new fr.iolabs.leaf.common.errors.ProblemFieldError("id", "REQUIRED", "Template id is required"));
        }
        if (smsTemplate.getContentPerLanguage() == null || smsTemplate.getContentPerLanguage().isEmpty()) {
            errors.add(new fr.iolabs.leaf.common.errors.ProblemFieldError("contentPerLanguage", "REQUIRED", "Content per language is required"));
        }
        if (!errors.isEmpty()) {
            throw new fr.iolabs.leaf.common.errors.ValidationException(errors);
        }
        if (this.smsTemplateRepository.existsById(smsTemplate.getId())) {
            throw new fr.iolabs.leaf.common.errors.AlreadyExistsException("SMS template " + smsTemplate.getId() + " already exists");
        }
        smsTemplate.setMetadata(smsTemplate.getMetadata());
        LeafSmsTemplate savedTemplate = this.smsTemplateRepository.save(smsTemplate);
        if (savedTemplate.getId() == null) {
            throw new InternalServerErrorException("Failed to save SMS template");
        }
        return ResourceResponses.created(savedTemplate.getId(), savedTemplate);
    }
}
