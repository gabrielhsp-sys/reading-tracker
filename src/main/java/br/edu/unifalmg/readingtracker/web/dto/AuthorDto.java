package br.edu.unifalmg.readingtracker.web.dto;

import br.edu.unifalmg.readingtracker.domain.Author;

/** Same shape as an author in seed.json; dates as YYYY-MM-DD. */
public record AuthorDto(Long id, String name, Long countryId, String birthDate, String deathDate) {

    public static AuthorDto from(Author author) {
        return new AuthorDto(
                author.getId(),
                author.getName(),
                author.getCountry() == null ? null : author.getCountry().getId(),
                author.getBirthDate() == null ? null : author.getBirthDate().toString(),
                author.getDeathDate() == null ? null : author.getDeathDate().toString());
    }
}
