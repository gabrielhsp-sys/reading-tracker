package br.edu.unifalmg.readingtracker.service;

import br.edu.unifalmg.readingtracker.domain.Theme;
import br.edu.unifalmg.readingtracker.repository.ThemeRepository;
import br.edu.unifalmg.readingtracker.web.dto.ThemeDto;
import br.edu.unifalmg.readingtracker.web.dto.ThemeRequest;
import br.edu.unifalmg.readingtracker.web.error.ApiException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ThemeService {

    private final ThemeRepository themes;

    public ThemeService(ThemeRepository themes) {
        this.themes = themes;
    }

    @Transactional(readOnly = true)
    public List<ThemeDto> findAll() {
        return themes.findAll(Sort.by("id")).stream().map(ThemeDto::from).toList();
    }

    /** Theme names are unique ignoring case: a repeated name is a 409 Conflict. */
    @Transactional
    public ThemeDto create(ThemeRequest request) {
        FieldErrors errors = new FieldErrors();
        String name = FieldErrors.clean(request.name());
        if (name == null) {
            errors.add("name", "Theme name is required");
        }
        errors.maxLength("name", name, FieldErrors.MAX_TEXT);
        errors.throwIfAny();

        if (themes.existsByNameIgnoreCase(name)) {
            throw ApiException.conflict("A theme with this name already exists");
        }
        return ThemeDto.from(themes.save(new Theme(name)));
    }
}
