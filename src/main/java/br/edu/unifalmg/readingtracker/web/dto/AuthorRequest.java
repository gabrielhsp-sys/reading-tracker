package br.edu.unifalmg.readingtracker.web.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Dates arrive as text so that an invalid date becomes a field message, not a parse error. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record AuthorRequest(String name, Long countryId, String birthDate, String deathDate) {
}
