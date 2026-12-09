package br.edu.unifalmg.readingtracker.web.dto;

import br.edu.unifalmg.readingtracker.domain.Theme;

public record ThemeDto(Long id, String name) {

    public static ThemeDto from(Theme theme) {
        return new ThemeDto(theme.getId(), theme.getName());
    }
}
