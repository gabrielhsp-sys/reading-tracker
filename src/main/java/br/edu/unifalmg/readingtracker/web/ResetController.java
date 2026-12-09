package br.edu.unifalmg.readingtracker.web;

import br.edu.unifalmg.readingtracker.seed.SeedService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** FR-07: deletes all data and loads seed.json again. */
@RestController
@RequestMapping("/api/reset")
public class ResetController {

    private final SeedService seed;

    public ResetController(SeedService seed) {
        this.seed = seed;
    }

    @PostMapping
    public ResponseEntity<Void> reset() {
        seed.reset();
        return ResponseEntity.noContent().build();
    }
}
