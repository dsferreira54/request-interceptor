package com.redhat.poc.requestinterceptor;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class RequestInterceptorApplicationTests {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void contextLoads() {
	}

	@Test
	void healthReturnsUp() throws Exception {
		mockMvc.perform(get("/health"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("UP"))
				.andExpect(jsonPath("$.component").value("request-interceptor"));
	}

	@Test
	void interceptAlwaysAllowsRequest() throws Exception {
		mockMvc.perform(post("/check/api")
						.contentType(MediaType.APPLICATION_JSON)
						.header("Authorization", "Bearer test-token")
						.header("X-Request-ID", "12345")
						.content("{\"name\":\"David\",\"language\":\"pt-BR\"}"))
				.andExpect(status().isOk())
				.andExpect(header().string("X-Inspected-By", "request-interceptor"))
				.andExpect(header().string("X-Inspection-Result", "allowed"))
				.andExpect(header().string("X-Request-Interceptor-Mode", "always-allow"))
				.andExpect(jsonPath("$.decision").value("ALLOW"))
				.andExpect(jsonPath("$.mode").value("always-allow"));
	}

}
