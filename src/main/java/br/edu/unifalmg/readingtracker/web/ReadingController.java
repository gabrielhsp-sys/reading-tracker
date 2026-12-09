package br.edu.unifalmg.readingtracker.web;

import br.edu.unifalmg.readingtracker.service.ReadingService;
import br.edu.unifalmg.readingtracker.web.dto.ReadingDto;
import br.edu.unifalmg.readingtracker.web.dto.ReadingRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** All readings, for the reading log. New readings are added through /api/books/{id}/readings. */
@RestController
@RequestMapping("/api/readings")
public class ReadingController {

    private final ReadingService service;

    public ReadingController(ReadingService service) {
        this.service = service;
    }

    @GetMapping
    public List<ReadingDto> list() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public ReadingDto get(@PathVariable Long id) {
        return service.findById(id);
    }

    @PutMapping("/{id}")
    public ReadingDto update(@PathVariable Long id, @RequestBody ReadingRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
