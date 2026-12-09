package br.edu.unifalmg.readingtracker.web;

import br.edu.unifalmg.readingtracker.service.CountryService;
import br.edu.unifalmg.readingtracker.web.dto.CountryDto;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Fixed list for the nationality field: read only. */
@RestController
@RequestMapping("/api/countries")
public class CountryController {

    private final CountryService service;

    public CountryController(CountryService service) {
        this.service = service;
    }

    @GetMapping
    public List<CountryDto> list() {
        return service.findAll();
    }
}
