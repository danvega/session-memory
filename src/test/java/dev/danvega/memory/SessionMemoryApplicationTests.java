package dev.danvega.memory;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

// The JDBC session store needs Postgres, so let Docker Compose start it for the test too.
// The test never calls the model, so any API key works.
@SpringBootTest(properties = {
		"spring.docker.compose.skip.in-tests=false",
		"spring.ai.openai.api-key=test"
})
class SessionMemoryApplicationTests {

	@Test
	void contextLoads() {
	}

}
