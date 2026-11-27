package dev.streamflix.web.dashboard.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
class IndexController {

	@GetMapping({ "/", "/schemas", "/query-builder", "/history" })
	String index() {
		return "forward:/index.html";
	}
}
