package dev.danvega.memory;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class SessionMemoryApplication {

	static void main(String[] args) {
		SpringApplication.run(SessionMemoryApplication.class, args);
	}

	// In-memory sessions: for tests and demos only.
	//
	// This is NOT a default. Spring AI never falls back to in-memory on its own.
	// The auto-config builds a SessionService only when it finds one SessionRepository bean.
	// Here that bean comes from the JDBC starter (JdbcSessionRepository, stored in Postgres).
	//
	// Uncomment this (and import InMemorySessionRepository, SessionRepository and Bean)
	// to keep sessions in a map instead. The JDBC repository backs off
	// (@ConditionalOnMissingBean), so this one wins. The catch:
	//   - everything is lost when the app restarts
	//   - it isn't shared, so two app instances each see different sessions
	// Fine for a unit test or a quick demo. Use a real store (JDBC) for anything else.
	// @Bean
	// SessionRepository sessionRepository() {
	// 	return InMemorySessionRepository.builder().build();
	// }

}
