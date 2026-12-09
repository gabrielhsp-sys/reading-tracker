package br.edu.unifalmg.readingtracker.web.dto;

import br.edu.unifalmg.readingtracker.domain.Country;

public record CountryDto(Long id, String name) {

    public static CountryDto from(Country country) {
        return new CountryDto(country.getId(), country.getName());
    }
}
