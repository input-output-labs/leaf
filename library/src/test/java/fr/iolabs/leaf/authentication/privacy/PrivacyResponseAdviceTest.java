package fr.iolabs.leaf.authentication.privacy;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.slf4j.LoggerFactory;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.http.server.ServletServerHttpResponse;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import fr.iolabs.leaf.LeafContext;
import fr.iolabs.leaf.common.annotations.Scope;
import fr.iolabs.leaf.common.pagination.PaginationResponse;
import fr.iolabs.leaf.eligibilities.LeafEligibilitiesService;
import fr.iolabs.leaf.eligibilities.LeafEligibility;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(OutputCaptureExtension.class)
class PrivacyResponseAdviceTest {

	@BeforeEach
	void enablePrivacyDebugLog() {
		((ch.qos.logback.classic.Logger) LoggerFactory.getLogger(PrivacyResponseAdvice.class))
				.setLevel(ch.qos.logback.classic.Level.DEBUG);
	}

	@Test
	void staysQuietWhenNothingWasHandled(CapturedOutput output) throws Exception {
		PrivacyResponseAdvice advice = advice(Set.of(Membership.class), event -> {
		});

		advice.beforeBodyWrite(group(), parameter("probe"), MediaType.APPLICATION_JSON,
				MappingJackson2HttpMessageConverter.class,
				new ServletServerHttpRequest(new MockHttpServletRequest("GET", "/api/groups/1")),
				new ServletServerHttpResponse(new MockHttpServletResponse()));

		assertThat(output).doesNotContain("PRIVACY CHECK");
	}

	@Test
	void publishesRegisteredTypesInsideContainersAndLogsAfter(CapturedOutput output) throws Exception {
		PrivacyResponseAdvice advice = advice(Set.of(Membership.class), event -> {
			if (event instanceof PrivacyCheckEvent<?> privacy) {
				privacy.handledBy(PrivacyResponseAdviceTest.class);
			}
		});
		Group group = group();

		Object returned = advice.beforeBodyWrite(group, parameter("scoped"), MediaType.APPLICATION_JSON,
				MappingJackson2HttpMessageConverter.class,
				new ServletServerHttpRequest(new MockHttpServletRequest("GET", "/api/groups/1")),
				new ServletServerHttpResponse(new MockHttpServletResponse()));

		assertThat(returned).isSameAs(group);
		assertThat(output).contains("PRIVACY CHECK GET /api/groups/1");
		assertThat(output).contains("meta: scope=account:read");
		assertThat(output).contains(Membership.class.getName() + " handlers: 1 " + PrivacyResponseAdviceTest.class.getName());
		assertThat(countOf(output, Membership.class.getName() + " handlers:")).isEqualTo(2);
		assertThat(output).doesNotContain(Note.class.getName());
		assertThat(output).doesNotContain("acc-secret");
		assertThat(output).doesNotContain("Acme");
	}

	@Test
	void publishesNestedRegisteredTypesAndPageItems(CapturedOutput output) throws Exception {
		PrivacyResponseAdvice advice = advice(Set.of(Membership.class, Note.class), event -> {
			if (event instanceof PrivacyCheckEvent<?> privacy) {
				privacy.handledBy(PrivacyResponseAdviceTest.class);
			}
		});
		Membership membership = membership("acc-secret");
		PaginationResponse<Membership> page = PaginationResponse.of(List.of(membership), 1, 20, 0);

		advice.beforeBodyWrite(page, parameter("probe"), MediaType.APPLICATION_JSON,
				MappingJackson2HttpMessageConverter.class,
				new ServletServerHttpRequest(new MockHttpServletRequest("GET", "/api/members")),
				new ServletServerHttpResponse(new MockHttpServletResponse()));

		assertThat(output).contains(Membership.class.getName() + " handlers: 1");
		assertThat(output).contains(Note.class.getName() + " handlers: 1");
		assertThat(output).doesNotContain("hidden-note");
	}

	private static PrivacyResponseAdvice advice(Set<Class<?>> types, ApplicationEventPublisher publisher) {
		PrivacyViewerService viewers = new PrivacyViewerService(new LeafContext(), new EmptyEligibilities());
		return new PrivacyResponseAdvice(viewers, publisher, new PrivacyTypeRegistry(types));
	}

	private static MethodParameter parameter(String method) throws NoSuchMethodException {
		return new MethodParameter(PrivacyResponseAdviceTest.class.getDeclaredMethod(method), -1);
	}

	private static int countOf(CapturedOutput output, String fragment) {
		String text = output.getAll();
		int count = 0;
		int from = 0;
		while (true) {
			int found = text.indexOf(fragment, from);
			if (found < 0) {
				return count;
			}
			count++;
			from = found + fragment.length();
		}
	}

	private static Group group() {
		Group group = new Group();
		group.name = "Acme";
		group.members = new ArrayList<>(List.of(membership("acc-secret"), membership("other")));
		return group;
	}

	private static Membership membership(String accountId) {
		Membership membership = new Membership();
		membership.accountId = accountId;
		membership.note = new Note();
		membership.note.text = "hidden-note";
		return membership;
	}

	@Scope("account:read")
	@SuppressWarnings("unused")
	private String scoped() {
		return null;
	}

	@SuppressWarnings("unused")
	private Group probe() {
		return null;
	}

	static class Group {
		String name;
		List<Membership> members;
	}

	static class Membership {
		String accountId;
		Note note;
	}

	static class Note {
		String text;
	}

	static class EmptyEligibilities extends LeafEligibilitiesService {
		@Override
		public Map<String, LeafEligibility> getEligibilities() {
			return Map.of();
		}
	}
}
