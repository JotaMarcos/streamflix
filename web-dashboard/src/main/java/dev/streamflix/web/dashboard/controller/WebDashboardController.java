package dev.streamflix.web.dashboard.controller;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestTemplate;

@RestController
@RequestMapping("/api/graphql")
@CrossOrigin(origins = "*")
class WebDashboardController {

	private final RestTemplate restTemplate = new RestTemplate();

	@Value("${streamflix.catalog-dgs-url:http://localhost:8081}")
	private String catalogDgsUrl;

	@Value("${streamflix.reviews-dgs-url:http://localhost:8082}")
	private String reviewsDgsUrl;

	@GetMapping("/introspect")
	ResponseEntity<?> introspect() {
		try {
			var catalogSchema = fetchSchema(catalogDgsUrl);
			var reviewsSchema = fetchSchema(reviewsDgsUrl);

			var merged = new LinkedHashMap<>(catalogSchema);
			mergeSchemas(merged, reviewsSchema);

			return ResponseEntity.ok(merged);
		} catch (Exception e) {
			return ResponseEntity.status(500).body(Map.of("error", e.getMessage()));
		}
	}

	@SuppressWarnings("unchecked")
	private Map<String, Object> fetchSchema(String baseUrl) {
		var query = """
			query IntrospectionQuery {
			  __schema {
			    queryType { name }
			    types {
			      kind name description
			      fields { name type { kind name } }
			    }
			  }
			}
			""";
		var body = Map.of("query", query);
		var response = restTemplate.postForObject(baseUrl + "/graphql", body, Map.class);
		return response != null ? response : new LinkedHashMap<>();
	}

	@SuppressWarnings("unchecked")
	private void mergeSchemas(Map<String, Object> target, Map<String, Object> source) {
		for (var entry : source.entrySet()) {
			if (!target.containsKey(entry.getKey())) {
				target.put(entry.getKey(), entry.getValue());
			}
		}
	}
}
