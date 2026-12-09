package br.edu.unifalmg.readingtracker.seed;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/** The structure of seed.json: five arrays whose records refer to each other by id. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record SeedData(List<CountryRow> countries, List<AuthorRow> authors, List<ThemeRow> themes,
                       List<BookRow> books, List<ReadingRow> readings) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CountryRow(Long id, String name) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record AuthorRow(Long id, String name, Long countryId, String birthDate, String deathDate) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ThemeRow(Long id, String name) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record BookRow(Long id, String title, List<Long> authorIds, Integer publicationYear,
                          String form, String mode, String content, List<Long> themeIds) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ReadingRow(Long id, Long bookId, String status, Integer yearRead, Double grade,
                             String recommendedBy, String priority, String notes) {
    }
}
