package com.pharma.pharmserv;

import static org.hamcrest.Matchers.equalTo;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;

import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import java.util.Objects;

public class WelcomeControllerTest extends IntegrationTestBase {

	@Test
	public void getHello() throws Exception {
		mvc.perform(MockMvcRequestBuilders.get("/ms")
				.accept(MediaType.APPLICATION_JSON))
				.andExpect(status().isOk())
				.andExpect(content().string(Objects.requireNonNull(equalTo("Pharmserv Microservices."))));
	}
}
