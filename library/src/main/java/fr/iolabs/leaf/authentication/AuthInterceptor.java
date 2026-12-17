package fr.iolabs.leaf.authentication;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import javax.annotation.Resource;
import javax.annotation.security.PermitAll;
import javax.servlet.http.Cookie;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import fr.iolabs.leaf.common.TokenService;
import fr.iolabs.leaf.common.utils.StringHasher;
import fr.iolabs.leaf.eligibilities.LeafEligibilitiesService;
import fr.iolabs.leaf.eligibilities.LeafEligibility;
import fr.iolabs.leaf.organization.LeafOrganizationRepository;
import fr.iolabs.leaf.organization.model.LeafOrganization;
import fr.iolabs.leaf.organization.model.OrganizationMembership;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.handler.HandlerInterceptorAdapter;

import fr.iolabs.leaf.LeafContext;
import fr.iolabs.leaf.authentication.model.LeafAccount;
import fr.iolabs.leaf.authentication.model.authentication.PrivateToken;
import fr.iolabs.leaf.common.annotations.AdminOnly;
import fr.iolabs.leaf.common.annotations.LeafCustomAuthorization;
import fr.iolabs.leaf.common.annotations.LeafEligibilityCheck;
import fr.iolabs.leaf.common.annotations.MandatoryOrganization;
import fr.iolabs.leaf.common.annotations.PermitWithXApiKey;
import fr.iolabs.leaf.common.annotations.Scope;
import fr.iolabs.leaf.common.errors.BadRequestException;
import fr.iolabs.leaf.common.errors.ForbiddenException;
import fr.iolabs.leaf.common.errors.UnauthorizedException;

public class AuthInterceptor extends HandlerInterceptorAdapter {

	private static final String AUTHORIZATION = "Authorization";
	private static final String ORGANIZATION = "Organization";

	@Resource(name = "coreContext")
	private LeafContext coreContext;

	@Autowired
	private TokenService tokenService;

	@Autowired
	private LeafAccountRepository accountRepository;

	@Autowired
	private LeafOrganizationRepository organizationRepository;

	@Autowired
	private LeafEligibilitiesService eligibilitiesService;

	@Autowired
	private ApplicationEventPublisher applicationEventPublisher;

	@Value("${x_api_key}")
	private String xApiKey;

	private static final String API_KEY_HEADER_NAME = "X-API-KEY";

	@Override
	public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
		if (handler instanceof HandlerMethod) {
			HandlerMethod method = (HandlerMethod) handler;

			boolean permitAll = method.hasMethodAnnotation(PermitAll.class);
			boolean adminOnly = method.hasMethodAnnotation(AdminOnly.class);
			boolean permitWithXApiKey = method.hasMethodAnnotation(PermitWithXApiKey.class);
			boolean mandatoryOrganization = method.hasMethodAnnotation(MandatoryOrganization.class);
			boolean leafEligibilityCheck = method.hasMethodAnnotation(LeafEligibilityCheck.class);
			boolean leafCustomAuthorization = method.hasMethodAnnotation(LeafCustomAuthorization.class);
			
			if (leafCustomAuthorization) {
				this.findConnectedAccount(request, method);
				String customAuthorization = method.getMethodAnnotation(LeafCustomAuthorization.class).value();
				LeafCustomAuthorizationEvent event = new LeafCustomAuthorizationEvent(this, customAuthorization, request, method);
				this.applicationEventPublisher.publishEvent(event);
				if (event.getError() != null) {
					if (this.coreContext.getAccount() != null) {
						throw new ForbiddenException(event.getError());
					}
					throw new UnauthorizedException(event.getError());
				}
			} else {
				this.findConnectedAccount(request, method);
				if (!permitAll) {
					if (permitWithXApiKey) {
					      boolean noGloballyDefinedAPIKey = this.xApiKey == null || this.xApiKey.isBlank();
					      if (!noGloballyDefinedAPIKey) {
					    	  String requestXApiKey = request.getHeader(API_KEY_HEADER_NAME);
					          boolean requestAccepted = this.xApiKey.toLowerCase().equalsIgnoreCase(requestXApiKey);

					          if (!requestAccepted) {
					            throw new BadRequestException("Wrong x-api-key");
					          }
					      }
					} else {
						boolean connected = this.coreContext.getAccount() != null;
						if (!connected) {
							throw new UnauthorizedException();
						}

						boolean isAdmin = this.coreContext.getAccount().isAdmin();
						if (adminOnly && !isAdmin) {
							throw new ForbiddenException();
						}
						boolean isOrganizationMember = this.isOrganizationMember();
						if (mandatoryOrganization && !isOrganizationMember) {
							throw new ForbiddenException();
						}
						if (leafEligibilityCheck) {
							String[] eligibilityKeys = method.getMethodAnnotation(LeafEligibilityCheck.class).value();
							Map<String, LeafEligibility> eligibilities = this.eligibilitiesService
									.getEligibilities(Arrays.asList(eligibilityKeys));

							for (String eligibilityKey : eligibilities.keySet()) {
								LeafEligibility eligibility = eligibilities.get(eligibilityKey);
								if (eligibility == null || !eligibility.eligible) {
									throw new ForbiddenException("eligibility check is false for " + eligibilityKey);
								}
							}
						}
					}
				}
			}
		}
		return true;
	}

	private boolean isOrganizationMember() {
		LeafAccount account = this.coreContext.getAccount();
		LeafOrganization organization = this.coreContext.getOrganization();
		if (account != null && account.isAdmin() && organization != null) {
			return true;
		}
		if (account != null && organization != null) {
			for (OrganizationMembership member : organization.getMembers()) {
				if (member.getAccountId().equals(account.getId())) {
					return true;
				}
			}
		}
		return false;
	}

	private void findConnectedAccount(HttpServletRequest request, HandlerMethod method) {
		String token = findToken(request, AUTHORIZATION);
		String organizationId = findToken(request, ORGANIZATION);

		if (token != null && !token.isEmpty()) {
			String accountId = tokenService.getAccountIdFromJWT(token);
			if (accountId == null) {
				return;
			}
			Optional<LeafAccount> account = this.accountRepository.findById(accountId);
			if (!account.isPresent()) {
				return;
			}

			if (tokenService.isSessionJWT(token)) {
				String hashedToken = StringHasher.hashString(token);
				boolean oneSessionTokenIsMatching = account.get().getAuthentication().getHashedSessionTokens().stream()
						.anyMatch(hashedToken::equals);

				if (!oneSessionTokenIsMatching) {
					return;
				}
			} else if (tokenService.isPrivateTokenJWT(token)) {
				PrivateToken privateToken = tokenService.getPrivateTokenFromPrivateTokenJWT(token);
				if (privateToken == null || privateToken.getSecretKey() == null) {
					return;
				}
				String hashSecretKey = StringHasher.hashString(privateToken.getSecretKey());
				Optional<PrivateToken> matchingToken = account.get().getAuthentication().getPrivateTokens().stream()
						.filter(aToken -> hashSecretKey.equals(aToken.getSecretKey()))
						.findFirst();

				if (matchingToken.isEmpty()) {
					return;
				}

				LocalDate expiration = matchingToken.get().getExpiration();
				if (expiration != null && expiration.isBefore(ZonedDateTime.now(ZoneOffset.UTC).toLocalDate())) {
					throw new UnauthorizedException("Access token expired");
				}

				Scope requiredScope = method.getMethodAnnotation(Scope.class);
				if (requiredScope == null) {
					throw new ForbiddenException("Access token scope rejected");
				}
				Set<String> grantedScopes = matchingToken.get().getScopes();
				if (grantedScopes == null || !grantedScopes.contains(requiredScope.value())) {
					throw new ForbiddenException("Access token scope rejected");
				}
			}

			coreContext.setAccount(account.get());
		}
		if (organizationId != null && !organizationId.isEmpty()) {
			Optional<LeafOrganization> organization = this.organizationRepository.findById(organizationId);
			if (organization.isPresent()) {
				coreContext.setOrganization(organization.get());
			}
		}
	}

	private String findToken(HttpServletRequest request, String tokenName) {
		String token = request.getParameter(tokenName);

		if (token == null) {
			token = request.getHeader(tokenName);
		}

		if (token == null) {
			Cookie[] cookies = request.getCookies();
			if (cookies != null) {
				for (Cookie cookie : cookies) {
					if (tokenName.equals(cookie.getName())) {
						token = cookie.getValue();
					}
				}
			}
		}
		return token;
	}
}