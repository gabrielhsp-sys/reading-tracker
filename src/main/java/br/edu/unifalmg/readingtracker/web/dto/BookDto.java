package br.edu.unifalmg.readingtracker.web.dto;

import br.edu.unifalmg.readingtracker.domain.Author;
import br.edu.unifalmg.readingtracker.domain.Book;
import br.edu.unifalmg.readingtracker.domain.Theme;

import java.util.List;

/** Same shape as a book in seed.json: authors and themes referenced by id. */
public record BookDto(Long id, String title, List<Long> authorIds, Integer publicationYear,
                      String form, String mode, String content, List<Long> themeIds) {

    public static BookDto from(Book book) {
        return new BookDto(
                book.getId(),
                book.getTitle(),
                book.getAuthors().stream().map(Author::getId).toList(),
                book.getPublicationYear(),
                book.getForm(),
                book.getMode(),
                book.getContent(),
                book.getThemes().stream().map(Theme::getId).toList());
    }
}
