package fr.iolabs.leaf.authentication;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import fr.iolabs.leaf.common.annotations.Scope;

@Service
public class LeafScopeService {

	private final ObjectProvider<RequestMappingHandlerMapping> handlerMappings;

	public LeafScopeService(ObjectProvider<RequestMappingHandlerMapping> handlerMappings) {
		this.handlerMappings = handlerMappings;
	}

	public List<String> listScopes() {
		Set<String> scopes = new TreeSet<>();
		this.handlerMappings.orderedStream().forEach(mapping -> {
			for (HandlerMethod handlerMethod : mapping.getHandlerMethods().values()) {
				Scope scope = handlerMethod.getMethodAnnotation(Scope.class);
				if (scope != null && scope.value() != null && !scope.value().isBlank()) {
					scopes.add(scope.value());
				}
			}
		});
		return new ArrayList<>(scopes);
	}
}
