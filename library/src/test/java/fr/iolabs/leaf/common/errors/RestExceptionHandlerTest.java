package fr.iolabs.leaf.common.errors;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class RestExceptionHandlerTest {

	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		mockMvc = MockMvcBuilders.standaloneSetup(new ErrorProbeController())
				.setControllerAdvice(new RestExceptionHandler())
				.build();
	}

	@Test
	void badRequestKeepsMessageAndAddsProblemFields() throws Exception {
		mockMvc.perform(get("/api/probe/bad-request"))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(RestExceptionHandler.PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.message").value("Bad request - missing name"))
				.andExpect(jsonPath("$.detail").value("Bad request - missing name"))
				.andExpect(jsonPath("$.title").value("Bad request"))
				.andExpect(jsonPath("$.code").value(ProblemCodes.INVALID_REQUEST))
				.andExpect(jsonPath("$.type").value(ProblemDetail.TYPE_BASE + "invalid-request"))
				.andExpect(jsonPath("$.instance").value("/api/probe/bad-request"))
				.andExpect(jsonPath("$.errors").doesNotExist());
	}

	@Test
	void unauthorizedStays401() throws Exception {
		mockMvc.perform(get("/api/probe/unauthorized"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.status").value(401))
				.andExpect(jsonPath("$.message").value("Unauthorized - eligibility check is false for admin"))
				.andExpect(jsonPath("$.code").value(ProblemCodes.UNAUTHORIZED))
				.andExpect(jsonPath("$.title").value("Unauthorized"));
	}

	@Test
	void notFoundKeepsLegacyEmptyDetail() throws Exception {
		mockMvc.perform(get("/api/probe/not-found"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("Resource not found - "))
				.andExpect(jsonPath("$.code").value(ProblemCodes.RESOURCE_NOT_FOUND))
				.andExpect(jsonPath("$.title").value("Resource not found"));
	}

	@Test
	void declaredInternalErrorStillExposesItsMessage() throws Exception {
		mockMvc.perform(get("/api/probe/internal"))
				.andExpect(status().isInternalServerError())
				.andExpect(jsonPath("$.message").value("Internal Server Error - Cannot create plan subscription"))
				.andExpect(jsonPath("$.code").value(ProblemCodes.INTERNAL_ERROR))
				.andExpect(jsonPath("$.title").value("Internal Server Error"));
	}

	@Test
	void unexpectedExceptionDoesNotLeakItsMessage() throws Exception {
		mockMvc.perform(get("/api/probe/unexpected"))
				.andExpect(status().isInternalServerError())
				.andExpect(content().contentTypeCompatibleWith(MediaType.parseMediaType("application/problem+json")))
				.andExpect(jsonPath("$.message").value("Internal Server Error"))
				.andExpect(jsonPath("$.detail").value("Internal Server Error"))
				.andExpect(jsonPath("$.code").value(ProblemCodes.INTERNAL_ERROR))
				.andExpect(content().string(not(containsString("db.account.find"))));
	}

	@Test
	void methodNotAllowedKeeps405() throws Exception {
		mockMvc.perform(get("/api/probe/post-only"))
				.andExpect(status().isMethodNotAllowed())
				.andExpect(content().contentTypeCompatibleWith(RestExceptionHandler.PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(405))
				.andExpect(jsonPath("$.code").value(ProblemCodes.METHOD_NOT_ALLOWED))
				.andExpect(jsonPath("$.message").value("Method Not Allowed"))
				.andExpect(header().string("Allow", containsString("POST")));
	}

	@RestController
	static class ErrorProbeController {

		@GetMapping("/api/probe/bad-request")
		public void badRequest() {
			throw new BadRequestException("missing name");
		}

		@GetMapping("/api/probe/unauthorized")
		public void unauthorized() {
			throw new UnauthorizedException("eligibility check is false for admin");
		}

		@GetMapping("/api/probe/not-found")
		public void notFound() {
			throw new NotFoundException();
		}

		@GetMapping("/api/probe/internal")
		public void internalError() {
			throw new InternalServerErrorException("Cannot create plan subscription");
		}

		@GetMapping("/api/probe/unexpected")
		public void unexpected() {
			throw new IllegalStateException("db.account.find secret");
		}

		@PostMapping("/api/probe/post-only")
		public void postOnly() {
		}
	}
}
