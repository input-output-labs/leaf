package fr.iolabs.leaf.mcp;

import java.io.InputStream;
import java.io.Reader;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.RecordComponent;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.security.Principal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.core.DefaultParameterNameDiscoverer;
import org.springframework.core.MethodParameter;
import org.springframework.core.ParameterNameDiscoverer;
import org.springframework.core.ResolvableType;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.http.HttpEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ValueConstants;
import org.springframework.web.method.HandlerMethod;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

final class McpJsonSchema {

	private static final int MAX_DEPTH = 8;
	private static final ParameterNameDiscoverer NAMES = new DefaultParameterNameDiscoverer();

	private McpJsonSchema() {
	}

	static Map<String, Object> requestOf(HandlerMethod handler) {
		return requestOf(handler.getMethod());
	}

	static Map<String, Object> responseOf(HandlerMethod handler) {
		return responseOf(handler.getMethod());
	}

	static Map<String, Object> requestOf(Method method) {
		Map<String, Object> path = new LinkedHashMap<>();
		List<String> pathRequired = new ArrayList<>();
		Map<String, Object> query = new LinkedHashMap<>();
		List<String> queryRequired = new ArrayList<>();
		Map<String, Object> headers = new LinkedHashMap<>();
		List<String> headersRequired = new ArrayList<>();
		Map<String, Object> body = null;
		boolean bodyRequired = false;

		for (int index = 0; index < method.getParameterCount(); index++) {
			MethodParameter parameter = new MethodParameter(method, index);
			parameter.initParameterNameDiscovery(NAMES);
			ResolvableType type = ResolvableType.forMethodParameter(parameter);
			Class<?> raw = type.resolve();
			if (skipped(raw)) {
				continue;
			}
			RequestBody bodyAnnotation = parameter.getParameterAnnotation(RequestBody.class);
			RequestPart partAnnotation = parameter.getParameterAnnotation(RequestPart.class);
			PathVariable pathAnnotation = parameter.getParameterAnnotation(PathVariable.class);
			RequestParam queryAnnotation = parameter.getParameterAnnotation(RequestParam.class);
			RequestHeader headerAnnotation = parameter.getParameterAnnotation(RequestHeader.class);

			if (bodyAnnotation != null || partAnnotation != null || isMultipart(raw)) {
				body = isMultipart(raw) ? stringSchema("binary") : schemaOf(type);
				bodyRequired = bodyAnnotation == null || bodyAnnotation.required();
				continue;
			}
			if (pathAnnotation != null) {
				String name = parameterName(parameter, firstName(pathAnnotation.value(), pathAnnotation.name()));
				path.put(name, schemaOf(type));
				if (pathAnnotation.required()) {
					pathRequired.add(name);
				}
				continue;
			}
			if (headerAnnotation != null) {
				String name = parameterName(parameter, firstName(headerAnnotation.value(), headerAnnotation.name()));
				if ("Authorization".equalsIgnoreCase(name) || "Organization".equalsIgnoreCase(name)) {
					continue;
				}
				headers.put(name, schemaOf(type));
				if (headerAnnotation.required()) {
					headersRequired.add(name);
				}
				continue;
			}
			if (queryAnnotation != null || isSimple(raw)) {
				String explicit = queryAnnotation == null ? null
						: firstName(queryAnnotation.value(), queryAnnotation.name());
				String name = parameterName(parameter, explicit);
				query.put(name, schemaOf(type));
				boolean required = queryAnnotation == null || queryAnnotation.required();
				if (queryAnnotation != null && !ValueConstants.DEFAULT_NONE.equals(queryAnnotation.defaultValue())) {
					required = false;
				}
				if (required) {
					queryRequired.add(name);
				}
				continue;
			}
			if (body == null) {
				body = schemaOf(type);
				bodyRequired = true;
			}
		}

		Map<String, Object> properties = new LinkedHashMap<>();
		List<String> required = new ArrayList<>();
		addGroup(properties, required, "path", path, pathRequired);
		addGroup(properties, required, "query", query, queryRequired);
		addGroup(properties, required, "headers", headers, headersRequired);
		if (body != null) {
			properties.put("body", body);
			if (bodyRequired) {
				required.add("body");
			}
		}
		return objectSchema(null, properties, required);
	}

	static Map<String, Object> responseOf(Method method) {
		ResolvableType type = unwrap(ResolvableType.forMethodReturnType(method));
		Class<?> raw = type.resolve();
		if (raw == null || raw == void.class || raw == Void.class) {
			return nullSchema();
		}
		return schemaOf(type);
	}

	private static void addGroup(Map<String, Object> properties, List<String> required, String name,
			Map<String, Object> group, List<String> groupRequired) {
		if (group.isEmpty()) {
			return;
		}
		properties.put(name, objectSchema(null, group, groupRequired));
		if (!groupRequired.isEmpty()) {
			required.add(name);
		}
	}

	private static Map<String, Object> schemaOf(ResolvableType type) {
		return schemaOf(unwrap(type), new ArrayDeque<>(), 0);
	}

	private static Map<String, Object> schemaOf(ResolvableType type, Deque<String> stack, int depth) {
		type = unwrap(type);
		Class<?> raw = type.resolve();
		if (raw == null) {
			return objectSchema(null, Map.of(), List.of());
		}
		if (raw.isArray()) {
			if (raw.getComponentType() == byte.class) {
				return stringSchema("byte");
			}
			return arraySchema(schemaOf(type.getComponentType(), stack, depth + 1));
		}
		if (isSimple(raw)) {
			return simpleSchema(raw);
		}
		if (Collection.class.isAssignableFrom(raw)) {
			return arraySchema(schemaOf(type.getGeneric(0), stack, depth + 1));
		}
		if (Map.class.isAssignableFrom(raw)) {
			Map<String, Object> schema = new LinkedHashMap<>();
			schema.put("type", "object");
			schema.put("additionalProperties", schemaOf(type.getGeneric(1), stack, depth + 1));
			return schema;
		}
		if (raw.isEnum()) {
			return enumSchema(raw);
		}
		return beanSchema(type, raw, stack, depth);
	}

	private static Map<String, Object> beanSchema(ResolvableType type, Class<?> raw, Deque<String> stack, int depth) {
		String key = type.toString();
		if (depth > MAX_DEPTH || stack.contains(key) || raw.getName().startsWith("java.")
				|| raw.getName().startsWith("javax.")) {
			return objectSchema(raw.getSimpleName(), Map.of(), List.of());
		}
		stack.addLast(key);
		try {
			Map<String, Object> properties = new LinkedHashMap<>();
			List<String> required = new ArrayList<>();
			if (raw.isRecord()) {
				for (RecordComponent component : raw.getRecordComponents()) {
					addProperty(properties, required, component.getName(),
							ResolvableType.forMethodParameter(new MethodParameter(component.getAccessor(), -1), type),
							stack, depth);
				}
			} else {
				List<Method> getters = new ArrayList<>();
				for (Method method : raw.getMethods()) {
					if (propertyName(method) != null) {
						getters.add(method);
					}
				}
				getters.sort((left, right) -> propertyName(left).compareTo(propertyName(right)));
				for (Method getter : getters) {
					if (ignored(raw, getter, propertyName(getter))) {
						continue;
					}
					String jsonName = jsonName(getter, propertyName(getter));
					ResolvableType propertyType = ResolvableType
							.forMethodParameter(new MethodParameter(getter, -1), type);
					addProperty(properties, required, jsonName, propertyType, stack, depth);
				}
				for (Field field : raw.getFields()) {
					if (Modifier.isStatic(field.getModifiers()) || properties.containsKey(field.getName())
							|| ignored(raw, field, field.getName())) {
						continue;
					}
					addProperty(properties, required, jsonName(field, field.getName()),
							ResolvableType.forField(field, type), stack, depth);
				}
			}
			return objectSchema(raw.getSimpleName(), properties, required);
		} finally {
			stack.removeLast();
		}
	}

	private static void addProperty(Map<String, Object> properties, List<String> required, String name,
			ResolvableType type, Deque<String> stack, int depth) {
		if (properties.containsKey(name)) {
			return;
		}
		properties.put(name, schemaOf(type, stack, depth + 1));
		Class<?> raw = unwrap(type).resolve();
		if (raw != null && raw.isPrimitive()) {
			required.add(name);
		}
	}

	private static String propertyName(Method method) {
		if (method.getParameterCount() != 0 || method.getReturnType() == void.class
				|| Modifier.isStatic(method.getModifiers()) || method.isBridge() || method.isSynthetic()
				|| method.getDeclaringClass() == Object.class) {
			return null;
		}
		String name = method.getName();
		if (name.startsWith("get") && name.length() > 3 && method.getReturnType() != void.class) {
			return java.beans.Introspector.decapitalize(name.substring(3));
		}
		if ((name.startsWith("is") && name.length() > 2)
				&& (method.getReturnType() == boolean.class || method.getReturnType() == Boolean.class)) {
			return java.beans.Introspector.decapitalize(name.substring(2));
		}
		return null;
	}

	private static boolean ignored(Class<?> owner, java.lang.reflect.AnnotatedElement element, String name) {
		if (AnnotatedElementUtils.hasAnnotation(element, JsonIgnore.class)) {
			return true;
		}
		JsonIgnoreProperties ignored = AnnotatedElementUtils.findMergedAnnotation(owner, JsonIgnoreProperties.class);
		if (ignored == null) {
			return false;
		}
		for (String property : ignored.value()) {
			if (name.equals(property)) {
				return true;
			}
		}
		return false;
	}

	private static String jsonName(java.lang.reflect.AnnotatedElement element, String fallback) {
		JsonProperty property = AnnotatedElementUtils.findMergedAnnotation(element, JsonProperty.class);
		if (property != null && property.value() != null && !property.value().isBlank()) {
			return property.value();
		}
		return fallback;
	}

	private static ResolvableType unwrap(ResolvableType type) {
		for (int depth = 0; depth < 4 && type != null && type != ResolvableType.NONE; depth++) {
			Class<?> raw = type.resolve();
			if (raw == null) {
				return type;
			}
			if (HttpEntity.class.isAssignableFrom(raw) || java.util.Optional.class.isAssignableFrom(raw)) {
				type = type.getGeneric(0);
				continue;
			}
			return type;
		}
		return type;
	}

	private static boolean skipped(Class<?> raw) {
		if (raw == null) {
			return true;
		}
		String name = raw.getName();
		return name.startsWith("javax.servlet.") || name.startsWith("jakarta.servlet.")
				|| name.startsWith("org.springframework.web.context.request.")
				|| name.equals("org.springframework.web.util.UriComponentsBuilder")
				|| name.endsWith("BindingResult") || Principal.class.isAssignableFrom(raw)
				|| InputStream.class.isAssignableFrom(raw) || Reader.class.isAssignableFrom(raw);
	}

	private static boolean isMultipart(Class<?> raw) {
		return raw != null && raw.getName().equals("org.springframework.web.multipart.MultipartFile");
	}

	private static boolean isSimple(Class<?> raw) {
		if (raw == null) {
			return false;
		}
		return raw.isPrimitive() || raw == String.class || raw == Boolean.class || raw == Character.class
				|| Number.class.isAssignableFrom(raw) || raw == UUID.class || raw.isEnum()
				|| Date.class.isAssignableFrom(raw) || raw.getName().startsWith("java.time.")
				|| raw.getName().equals("org.bson.types.ObjectId");
	}

	private static Map<String, Object> simpleSchema(Class<?> raw) {
		if (raw == boolean.class || raw == Boolean.class) {
			return Map.of("type", "boolean");
		}
		if (raw == char.class || raw == Character.class || raw == String.class || raw == UUID.class
				|| raw.getName().equals("org.bson.types.ObjectId")) {
			return raw == UUID.class ? stringSchema("uuid") : Map.of("type", "string");
		}
		if (raw == float.class || raw == Float.class || raw == double.class || raw == Double.class
				|| raw == BigDecimal.class) {
			return Map.of("type", "number");
		}
		if (raw.isPrimitive() || raw == Byte.class || raw == Short.class || raw == Integer.class || raw == Long.class
				|| raw == BigInteger.class) {
			return Map.of("type", "integer");
		}
		if (raw == LocalDate.class) {
			return stringSchema("date");
		}
		if (raw == LocalTime.class) {
			return stringSchema("time");
		}
		if (raw == LocalDateTime.class || raw == OffsetDateTime.class || raw == ZonedDateTime.class
				|| raw == Instant.class || Date.class.isAssignableFrom(raw)) {
			return stringSchema("date-time");
		}
		if (raw.isEnum()) {
			return enumSchema(raw);
		}
		return Map.of("type", "string");
	}

	private static Map<String, Object> enumSchema(Class<?> raw) {
		List<String> values = new ArrayList<>();
		for (Object constant : raw.getEnumConstants()) {
			values.add(((Enum<?>) constant).name());
		}
		Map<String, Object> schema = new LinkedHashMap<>();
		schema.put("type", "string");
		schema.put("enum", values);
		return schema;
	}

	private static Map<String, Object> stringSchema(String format) {
		Map<String, Object> schema = new LinkedHashMap<>();
		schema.put("type", "string");
		schema.put("format", format);
		return schema;
	}

	private static Map<String, Object> arraySchema(Map<String, Object> items) {
		Map<String, Object> schema = new LinkedHashMap<>();
		schema.put("type", "array");
		schema.put("items", items);
		return schema;
	}

	private static Map<String, Object> objectSchema(String title, Map<String, Object> properties,
			List<String> required) {
		Map<String, Object> schema = new LinkedHashMap<>();
		schema.put("type", "object");
		if (title != null && !title.isBlank()) {
			schema.put("title", title);
		}
		schema.put("properties", properties);
		if (required != null && !required.isEmpty()) {
			schema.put("required", List.copyOf(required));
		}
		return schema;
	}

	private static Map<String, Object> nullSchema() {
		return Map.of("type", "null");
	}

	private static String parameterName(MethodParameter parameter, String explicit) {
		if (explicit != null && !explicit.isBlank()) {
			return explicit;
		}
		String name = parameter.getParameterName();
		if (name == null || name.isBlank()) {
			return "arg" + parameter.getParameterIndex();
		}
		return name;
	}

	private static String firstName(String value, String name) {
		if (value != null && !value.isBlank()) {
			return value;
		}
		if (name != null && !name.isBlank()) {
			return name;
		}
		return null;
	}
}
