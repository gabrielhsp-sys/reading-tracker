package br.edu.unifalmg.readingtracker.web;

import br.edu.unifalmg.readingtracker.service.ThemeService;
import br.edu.unifalmg.readingtracker.web.dto.ThemeDto;
import br.edu.unifalmg.readingtracker.web.dto.ThemeRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/themes")
public class ThemeController {

    private final ThemeService service;

    public ThemeController(ThemeService service) {
        this.service = service;
    }

    @GetMapping
    public List<ThemeDto> list() {
        return service.findAll();
    }

    @PostMapping
    public ResponseEntity<ThemeDto> create(@RequestBody ThemeRequest request) {
        ThemeDto created = service.create(request);
        return ResponseEntity.created(URI.create("/api/themes/" + created.id())).body(created);
    }
}
