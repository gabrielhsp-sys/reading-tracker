package br.edu.unifalmg.readingtracker.service;

import br.edu.unifalmg.readingtracker.repository.CountryRepository;
import br.edu.unifalmg.readingtracker.web.dto.CountryDto;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Countries are a fixed list from the seed: read only. */
@Service
public class CountryService {

    private final CountryRepository countries;

    public CountryService(CountryRepository countries) {
        this.countries = countries;
    }

    @Transactional(readOnly = true)
    public List<CountryDto> findAll() {
        return countries.findAll(Sort.by("id")).stream().map(CountryDto::from).toList();
    }
}
