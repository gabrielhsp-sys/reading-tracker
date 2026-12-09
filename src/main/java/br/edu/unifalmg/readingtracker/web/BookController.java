package br.edu.unifalmg.readingtracker.web;

import br.edu.unifalmg.readingtracker.service.BookService;
import br.edu.unifalmg.readingtracker.service.ReadingService;
import br.edu.unifalmg.readingtracker.web.dto.BookDto;
import br.edu.unifalmg.readingtracker.web.dto.BookRequest;
import br.edu.unifalmg.readingtracker.web.dto.ReadingDto;
import br.edu.unifalmg.readingtracker.web.dto.ReadingRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/books")
public class BookController {

    private final BookService books;
    private final ReadingService readings;

    public BookController(BookService books, ReadingService readings) {
        this.books = books;
        this.readings = readings;
    }

    @GetMapping
    public List<BookDto> list() {
        return books.findAll();
    }

    @GetMapping("/{id}")
    public BookDto get(@PathVariable Long id) {
        return books.findById(id);
    }

    @PostMapping
    public ResponseEntity<BookDto> create(@RequestBody BookRequest request) {
        BookDto created = books.create(request);
        return ResponseEntity.created(URI.create("/api/books/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    public BookDto update(@PathVariable Long id, @RequestBody BookRequest request) {
        return books.update(id, request);
    }

    /** Also deletes the book's readings. */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        books.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/readings")
    public List<ReadingDto> listReadings(@PathVariable Long id) {
        return readings.findByBook(id);
    }

    @PostMapping("/{id}/readings")
    public ResponseEntity<ReadingDto> addReading(@PathVariable Long id, @RequestBody ReadingRequest request) {
        ReadingDto created = readings.create(id, request);
        return ResponseEntity.created(URI.create("/api/readings/" + created.id())).body(created);
    }
}
