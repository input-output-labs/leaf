package fr.iolabs.leaf.authentication.privacy;

import java.io.InputStream;
import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.core.MethodParameter;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import fr.iolabs.leaf.common.pagination.PaginationResponse;

/**
 * Avant la sérialisation, publie un {@link PrivacyCheckEvent} pour chaque ressource
 * dont le type a un listener. Le log n'est écrit qu'ensuite, et seulement si un listener
 * s'est enregistré.
 */
@ControllerAdvice
public class PrivacyResponseAdvice implements ResponseBodyAdvice<Object> {

	private static final Logger LOGGER = LoggerFactory.getLogger(PrivacyResponseAdvice.class);

	private static final int MAX_DEPTH = 8;

	private final PrivacyViewerService viewers;
	private final ApplicationEventPublisher events;
	private final PrivacyTypeRegistry registry;

	public PrivacyResponseAdvice() {
		this(null, null, null);
	}

	@Autowired
	public PrivacyResponseAdvice(PrivacyViewerService viewers, ApplicationEventPublisher events,
			PrivacyTypeRegistry registry) {
		this.viewers = viewers;
		this.events = events;
		this.registry = registry;
	}

	@Override
	public boolean supports(MethodParameter returnType, Class<? extends HttpMessageConverter<?>> converterType) {
		return true;
	}

	@Override
	public Object beforeBodyWrite(Object body, MethodParameter returnType, MediaType selectedContentType,
			Class<? extends HttpMessageConverter<?>> selectedConverterType, ServerHttpRequest request,
			ServerHttpResponse response) {
		if (body == null || isOpaque(body) || this.viewers == null || this.events == null || this.registry == null
				|| !this.registry.hasTypes()) {
			return body;
		}

		PrivacyViewer viewer = this.viewers.current();
		PrivacyMeta meta = rememberMeta(returnType);
		List<String> lines = new ArrayList<>();
		visit(body, viewer, meta, java.util.Collections.newSetFromMap(new IdentityHashMap<>()), lines, 0, true,
				Location.root());
		if (lines.isEmpty()) {
			return body;
		}

		String method = request.getMethod() == null ? "?" : request.getMethod().name();
		String path = request.getURI() == null ? "?" : request.getURI().getPath();
		LOGGER.debug("\n======== PRIVACY CHECK {} {} ========\n{}\n{}\n{}\n======== END PRIVACY CHECK ========",
				method, path, describeViewer(viewer), describeMeta(meta), String.join("\n", lines));
		return body;
	}

	private void visit(Object node, PrivacyViewer viewer, PrivacyMeta meta, Set<Object> seen, List<String> lines,
			int depth, boolean root, Location location) {
		if (node == null || depth > MAX_DEPTH || isOpaque(node) || isSimple(node.getClass())) {
			return;
		}
		if (!seen.add(node)) {
			return;
		}
		boolean privacyType = this.registry.isPrivacyType(node.getClass());
		if (privacyType) {
			lines.addAll(publish(node, viewer, meta, location));
		}
		if (isContainer(node)) {
			unwrap(node, viewer, meta, seen, lines, depth, location);
			return;
		}
		if (privacyType || root) {
			walkFields(node, viewer, meta, seen, lines, depth, location);
		}
	}

	private List<String> publish(Object node, PrivacyViewer viewer, PrivacyMeta meta, Location location) {
		PrivacyCheckEvent<Object> event = new PrivacyCheckEvent<>(this, node, viewer, meta, location.parent,
				location.field, location.ancestors);
		this.events.publishEvent(event);
		if (event.handlers().isEmpty()) {
			return List.of();
		}
		return List.of(node.getClass().getName() + " " + describeHandlers(event.handlers()));
	}

	private void unwrap(Object node, PrivacyViewer viewer, PrivacyMeta meta, Set<Object> seen, List<String> lines,
			int depth, Location location) {
		if (node instanceof Optional) {
			((Optional<?>) node).ifPresent(value -> visit(value, viewer, meta, seen, lines, depth + 1, false, location));
			return;
		}
		if (node instanceof PaginationResponse) {
			for (Object item : ((PaginationResponse<?>) node).getItems()) {
				visit(item, viewer, meta, seen, lines, depth + 1, false, location);
			}
			return;
		}
		if (node instanceof Map) {
			for (Map.Entry<?, ?> entry : ((Map<?, ?>) node).entrySet()) {
				visit(entry.getKey(), viewer, meta, seen, lines, depth + 1, false, location);
				visit(entry.getValue(), viewer, meta, seen, lines, depth + 1, false, location);
			}
			return;
		}
		if (node instanceof Collection) {
			for (Object item : (Collection<?>) node) {
				visit(item, viewer, meta, seen, lines, depth + 1, false, location);
			}
			return;
		}
		if (node.getClass().isArray() && !node.getClass().getComponentType().isPrimitive()) {
			int length = Array.getLength(node);
			for (int index = 0; index < length; index++) {
				visit(Array.get(node, index), viewer, meta, seen, lines, depth + 1, false, location);
			}
		}
	}

	private void walkFields(Object node, PrivacyViewer viewer, PrivacyMeta meta, Set<Object> seen, List<String> lines,
			int depth, Location location) {
		Class<?> current = node.getClass();
		Location childLocation = location.child(node);
		while (current != null && current != Object.class) {
			for (Field field : current.getDeclaredFields()) {
				if (Modifier.isStatic(field.getModifiers()) || field.isSynthetic()) {
					continue;
				}
				try {
					field.setAccessible(true);
					visit(field.get(node), viewer, meta, seen, lines, depth + 1, false, childLocation.withField(field.getName()));
				} catch (ReflectiveOperationException ignored) {
					// champ inaccessible : la ressource imbriquée reste non visitée
				}
			}
			current = current.getSuperclass();
		}
	}

	private static final class Location {
		private final Object parent;
		private final String field;
		private final List<Object> ancestors;

		private Location(Object parent, String field, List<Object> ancestors) {
			this.parent = parent;
			this.field = field;
			this.ancestors = ancestors;
		}

		private static Location root() {
			return new Location(null, null, List.of());
		}

		private Location child(Object parent) {
			List<Object> next = new ArrayList<>(this.ancestors);
			next.add(parent);
			return new Location(parent, null, List.copyOf(next));
		}

		private Location withField(String field) {
			return new Location(this.parent, field, this.ancestors);
		}
	}

	private PrivacyMeta rememberMeta(MethodParameter returnType) {
		PrivacyMeta meta = PrivacyMeta.from(returnType);
		if (this.viewers == null) {
			return meta;
		}
		return this.viewers.remember(meta);
	}

	private static String describeHandlers(List<Class<?>> handlers) {
		String names = handlers.stream().map(Class::getName).collect(Collectors.joining(", "));
		return "handlers: " + handlers.size() + " " + names;
	}

	private static String describeMeta(PrivacyMeta meta) {
		String scope = meta.scope() == null ? "none" : meta.scope();
		return "meta: scope=" + scope;
	}

	private static String describeViewer(PrivacyViewer viewer) {
		String account = viewer.account() == null ? "anonymous" : viewer.account().getId();
		String organization = viewer.organization() == null ? "none" : viewer.organization().getId();
		return "viewer: account=" + account + " organization=" + organization + " eligibilities="
				+ viewer.eligibilities().size();
	}

	private static boolean isContainer(Object node) {
		return node instanceof Collection
				|| node instanceof Map
				|| node instanceof Optional
				|| node instanceof PaginationResponse
				|| node.getClass().isArray();
	}

	private static boolean isOpaque(Object body) {
		return body instanceof byte[]
				|| body instanceof Resource
				|| body instanceof InputStream
				|| body instanceof StreamingResponseBody;
	}

	private static boolean isSimple(Class<?> type) {
		return type.isPrimitive()
				|| type.isEnum()
				|| CharSequence.class.isAssignableFrom(type)
				|| Number.class.isAssignableFrom(type)
				|| type == Boolean.class
				|| type == Character.class
				|| type.getName().startsWith("java.time.")
				|| type == java.util.Date.class
				|| type == Class.class;
	}
}
