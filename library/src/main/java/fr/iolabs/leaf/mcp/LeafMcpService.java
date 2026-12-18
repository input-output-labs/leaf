package fr.iolabs.leaf.mcp;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.annotation.security.PermitAll;
import javax.servlet.http.HttpServletRequest;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import fr.iolabs.leaf.LeafContext;
import fr.iolabs.leaf.authentication.LeafAccountRepository;
import fr.iolabs.leaf.authentication.model.LeafAccount;
import fr.iolabs.leaf.authentication.model.authentication.PrivateToken;
import fr.iolabs.leaf.common.TokenService;
import fr.iolabs.leaf.common.annotations.AdminOnly;
import fr.iolabs.leaf.common.annotations.LeafCustomAuthorization;
import fr.iolabs.leaf.common.annotations.LeafEligibilityCheck;
import fr.iolabs.leaf.common.annotations.MCPInclude;
import fr.iolabs.leaf.common.annotations.MandatoryOrganization;
import fr.iolabs.leaf.common.annotations.Scope;
import fr.iolabs.leaf.common.errors.UnauthorizedException;
import fr.iolabs.leaf.common.utils.StringHasher;
import fr.iolabs.leaf.eligibilities.LeafEligibilitiesService;
import fr.iolabs.leaf.eligibilities.LeafEligibility;
import fr.iolabs.leaf.organization.model.LeafOrganization;
import fr.iolabs.leaf.organization.model.OrganizationMembership;

@Service
public class LeafMcpService {

	private static final String AUTHORIZATION = "Authorization";

	private final ObjectProvider<RequestMappingHandlerMapping> handlerMappings;
	private final LeafContext context;
	private final LeafAccountRepository accountRepository;
	private final TokenService tokenService;
	private final LeafEligibilitiesService eligibilitiesService;

	public LeafMcpService(ObjectProvider<RequestMappingHandlerMapping> handlerMappings,
			@Qualifier("coreContext") LeafContext context, LeafAccountRepository accountRepository,
			TokenService tokenService, LeafEligibilitiesService eligibilitiesService) {
		this.handlerMappings = handlerMappings;
		this.context = context;
		this.accountRepository = accountRepository;
		this.tokenService = tokenService;
		this.eligibilitiesService = eligibilitiesService;
	}

	public McpCatalog catalog(String apiKey, HttpServletRequest request) {
		McpCaller caller = resolveCaller(apiKey, request);
		McpCatalog catalog = new McpCatalog();
		if (caller == null) {
			return catalog;
		}
		this.handlerMappings.orderedStream().forEach(mapping -> mapping.getHandlerMethods()
				.forEach((info, handler) -> add(catalog, info, handler, caller)));
		catalog.getTools().sort(Comparator.comparing(McpEntry::getName));
		catalog.getResources().sort(Comparator.comparing(McpEntry::getName));
		return catalog;
	}

	private void add(McpCatalog catalog, RequestMappingInfo info, HandlerMethod handler, McpCaller caller) {
		MCPInclude include = handler.getMethodAnnotation(MCPInclude.class);
		if (include == null || include.name() == null || include.name().isBlank()) {
			return;
		}
		if (handler.getMethodAnnotation(LeafCustomAuthorization.class) != null) {
			return;
		}
		Scope scope = handler.getMethodAnnotation(Scope.class);
		String scopeValue = scope == null || scope.value() == null || scope.value().isBlank() ? null : scope.value();
		String[] eligibilities = eligibilitiesOf(handler);
		Map<String, Object> requestSchema = McpJsonSchema.requestOf(handler);
		Map<String, Object> responseSchema = McpJsonSchema.responseOf(handler);
		for (String path : paths(info)) {
			for (String method : methods(info)) {
				McpEndpoint endpoint = new McpEndpoint(include.name(), include.description(), method, path, scopeValue,
						handler.hasMethodAnnotation(AdminOnly.class), handler.hasMethodAnnotation(PermitAll.class),
						handler.hasMethodAnnotation(MandatoryOrganization.class), eligibilities, requestSchema,
						responseSchema);
				if (McpCatalogFilter.accessible(endpoint, caller) && eligibilitiesAllow(endpoint, caller)) {
					McpCatalogFilter.place(catalog, endpoint);
				}
			}
		}
	}

	private boolean eligibilitiesAllow(McpEndpoint endpoint, McpCaller caller) {
		if (endpoint.permitAll || endpoint.eligibilities.length == 0) {
			return true;
		}
		if (caller.account == null) {
			return false;
		}
		List<String> keys = new ArrayList<>();
		for (String key : endpoint.eligibilities) {
			if (key != null && !key.isBlank()) {
				keys.add(key);
			}
		}
		if (keys.isEmpty()) {
			return true;
		}
		Map<String, LeafEligibility> found = this.eligibilitiesService.getEligibilities(this.context.getOrganization(),
				caller.account, keys);
		for (String key : keys) {
			LeafEligibility eligibility = found.get(key);
			if (eligibility == null || !eligibility.eligible) {
				return false;
			}
		}
		return true;
	}

	private McpCaller resolveCaller(String apiKey, HttpServletRequest request) {
		String key = explicitKey(apiKey, request);
		if (key != null) {
			return callerFromApiKey(key);
		}
		LeafAccount account = this.context.getAccount();
		if (account == null) {
			return null;
		}
		return new McpCaller(false, account.isAdmin(), organizationMember(account), Set.of(), account);
	}

	private String explicitKey(String apiKey, HttpServletRequest request) {
		if (apiKey != null && !apiKey.isBlank()) {
			return apiKey.trim();
		}
		if (request == null) {
			return null;
		}
		String token = request.getHeader(AUTHORIZATION);
		if (token == null || token.isBlank()) {
			token = request.getParameter(AUTHORIZATION);
		}
		if (token == null || token.isBlank()) {
			return null;
		}
		if (token.regionMatches(true, 0, "Bearer ", 0, 7)) {
			token = token.substring(7).trim();
		}
		try {
			return this.tokenService.isPrivateTokenJWT(token) ? token : null;
		} catch (RuntimeException exception) {
			return null;
		}
	}

	private McpCaller callerFromApiKey(String apiKey) {
		try {
			if (!this.tokenService.isPrivateTokenJWT(apiKey)) {
				throw new UnauthorizedException("Invalid api key");
			}
			String accountId = this.tokenService.getAccountIdFromJWT(apiKey);
			PrivateToken presented = this.tokenService.getPrivateTokenFromPrivateTokenJWT(apiKey);
			if (accountId == null || presented == null || presented.getSecretKey() == null) {
				throw new UnauthorizedException("Invalid api key");
			}
			LeafAccount account = this.accountRepository.findById(accountId)
					.orElseThrow(() -> new UnauthorizedException("Invalid api key"));
			if (account.getAuthentication() == null || account.getAuthentication().getPrivateTokens() == null) {
				throw new UnauthorizedException("Invalid api key");
			}
			String hashSecretKey = StringHasher.hashString(presented.getSecretKey());
			PrivateToken stored = account.getAuthentication().getPrivateTokens().stream()
					.filter(token -> hashSecretKey.equals(token.getSecretKey())).findFirst()
					.orElseThrow(() -> new UnauthorizedException("Invalid api key"));
			LocalDate expiration = stored.getExpiration();
			if (expiration != null && expiration.isBefore(ZonedDateTime.now(ZoneOffset.UTC).toLocalDate())) {
				throw new UnauthorizedException("Invalid api key");
			}
			Set<String> scopes = stored.getScopes() == null ? Set.of() : stored.getScopes();
			return new McpCaller(true, account.isAdmin(), organizationMember(account), scopes, account);
		} catch (UnauthorizedException exception) {
			throw exception;
		} catch (RuntimeException exception) {
			throw new UnauthorizedException("Invalid api key");
		}
	}

	private boolean organizationMember(LeafAccount account) {
		LeafOrganization organization = this.context.getOrganization();
		if (account == null || organization == null) {
			return false;
		}
		if (account.isAdmin()) {
			return true;
		}
		if (organization.getMembers() == null || account.getId() == null) {
			return false;
		}
		for (OrganizationMembership member : organization.getMembers()) {
			if (account.getId().equals(member.getAccountId())) {
				return true;
			}
		}
		return false;
	}

	private static String[] eligibilitiesOf(HandlerMethod handler) {
		LeafEligibilityCheck check = handler.getMethodAnnotation(LeafEligibilityCheck.class);
		if (check == null || check.value() == null) {
			return new String[0];
		}
		return check.value();
	}

	private static List<String> paths(RequestMappingInfo info) {
		List<String> paths = new ArrayList<>();
		if (info.getPathPatternsCondition() != null) {
			info.getPathPatternsCondition().getPatterns()
					.forEach(pattern -> paths.add(pattern.getPatternString()));
		}
		if (paths.isEmpty() && info.getPatternsCondition() != null) {
			paths.addAll(info.getPatternsCondition().getPatterns());
		}
		return paths;
	}

	private static List<String> methods(RequestMappingInfo info) {
		List<String> methods = new ArrayList<>();
		Set<RequestMethod> declared = info.getMethodsCondition().getMethods();
		if (declared.isEmpty()) {
			methods.add("*");
			return methods;
		}
		for (RequestMethod method : declared) {
			methods.add(method.name());
		}
		return methods;
	}
}
