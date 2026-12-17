package fr.iolabs.leaf.common;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

class ResourceResponsesTest {

	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		mockMvc = MockMvcBuilders.standaloneSetup(new CreationProbeController())
				.setMessageConverters(new MappingJackson2HttpMessageConverter())
				.build();
	}

	@Test
	void creationReturns201WithLocationAndTheSameBody() throws Exception {
		mockMvc.perform(post("/api/rooms"))
				.andExpect(status().isCreated())
				.andExpect(header().string("Location", org.hamcrest.Matchers.endsWith("/api/rooms/room-1")))
				.andExpect(jsonPath("$.id").value("room-1"))
				.andExpect(jsonPath("$.name").value("Salon"));
	}

	@Test
	void creationWithoutIdReturns201WithoutLocation() throws Exception {
		mockMvc.perform(post("/api/account/user"))
				.andExpect(status().isCreated())
				.andExpect(header().doesNotExist("Location"))
				.andExpect(jsonPath("$.email").value("ada@example.com"));
	}

	@Test
	void voidDeleteReturns204() throws Exception {
		mockMvc.perform(delete("/api/rooms/room-1"))
				.andExpect(status().isNoContent());
	}

	@RestController
	static class CreationProbeController {

	@PostMapping("/api/rooms")
		public ResponseEntity<CreatedResource> createRoom() {
			CreatedResource room = new CreatedResource();
			room.id = "room-1";
			room.name = "Salon";
			return ResourceResponses.created(room.id, room);
		}

		@PostMapping("/api/account/user")
		public ResponseEntity<CreatedAccount> createAccount() {
			CreatedAccount account = new CreatedAccount();
			account.email = "ada@example.com";
			return ResourceResponses.created(account);
		}

		@DeleteMapping("/api/rooms/{id}")
		@ResponseStatus(HttpStatus.NO_CONTENT)
		public void deleteRoom() {
		}
	}

	static class CreatedResource {
		public String id;
		public String name;
	}

	static class CreatedAccount {
		public String email;
	}
}
