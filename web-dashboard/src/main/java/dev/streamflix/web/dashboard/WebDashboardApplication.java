package dev.streamflix.web.dashboard;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.web.client.RestTemplate;

// Sem CORS de propósito: o frontend usa URLs relativas e, em desenvolvimento, o proxy do ng serve repassa /api.
// Uma lista de origens aqui recusaria com 403 os POSTs do dev server fora da porta 4200 (veja DevProxyRequestsTest).
@SpringBootApplication
public class WebDashboardApplication {

	public static void main(String[] args) {
		SpringApplication.run(WebDashboardApplication.class, args);
	}

	@Bean
	RestTemplate restTemplate() {
		return new RestTemplate();
	}
}
