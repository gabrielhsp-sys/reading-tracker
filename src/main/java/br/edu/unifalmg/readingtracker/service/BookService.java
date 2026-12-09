package br.edu.unifalmg.readingtracker.service;

import br.edu.unifalmg.readingtracker.domain.Author;
import br.edu.unifalmg.readingtracker.domain.Book;
import br.edu.unifalmg.readingtracker.domain.Theme;
import br.edu.unifalmg.readingtracker.domain.Vocabulary;
import br.edu.unifalmg.readingtracker.repository.AuthorRepository;
import br.edu.unifalmg.readingtracker.repository.BookRepository;
import br.edu.unifalmg.readingtracker.repository.ReadingRepository;
import br.edu.unifalmg.readingtracker.repository.ThemeRepository;
import br.edu.unifalmg.readingtracker.web.dto.BookDto;
import br.edu.unifalmg.readingtracker.web.dto.BookRequest;
import br.edu.unifalmg.readingtracker.web.error.ApiException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Year;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class BookService {

    private final BookRepository books;
    private final AuthorRepository authors;
    private final ThemeRepository themes;
    private final ReadingRepository readings;

    public BookService(BookRepository books, AuthorRepository authors, ThemeRepository themes,
                       ReadingRepository readings) {
        this.books = books;
        this.authors = authors;
        this.themes = themes;
        this.readings = readings;
    }

    @Transactional(readOnly = true)
    public List<BookDto> findAll() {
        return books.findAll(Sort.by("id")).stream().map(BookDto::from).toList();
    }

    @Transactional(readOnly = true)
    public BookDto findById(Long id) {
        return BookDto.from(get(id));
    }

    @Transactional
    public BookDto create(BookRequest request) {
        Book book = new Book();
        apply(book, request, null);
        return BookDto.from(books.save(book));
    }

    @Transactional
    public BookDto update(Long id, BookRequest request) {
        Book book = get(id);
        apply(book, request, id);
        return BookDto.from(book);
    }

    /** Deleting a book also deletes its readings. */
    @Transactional
    public void delete(Long id) {
        Book book = get(id);
        readings.deleteAll(readings.findByBookId(id));
        books.delete(book);
    }

    Book get(Long id) {
        return books.findById(id).orElseThrow(() -> ApiException.notFound("Book not found"));
    }

    /** Section 4 rules for a book; on success copies the values into the entity. */
    private void apply(Book book, BookRequest request, Long currentId) {
        FieldErrors errors = new FieldErrors();

        String title = FieldErrors.clean(request.title());
        if (title == null) {
            errors.add("title", "Title is required");
        }
        errors.maxLength("title", title, FieldErrors.MAX_TEXT);

        List<Author> chosenAuthors = pick(request.authorIds(), authors.findAllById(safe(request.authorIds())),
                Author::getId, errors, "authorIds",
                "Choose authors from the existing list", "The same author was chosen twice");

        Integer year = errors.wholeNumber("publicationYear", request.publicationYear());
        if (year != null) {
            if (year == 0) {
                errors.add("publicationYear", "Year 0 does not exist (1 BC is followed by AD 1)");
            } else if (year > Year.now().getValue()) {
                errors.add("publicationYear", "Publication year cannot be in the future");
            } else if (currentId != null) {
                Integer earliest = readings.findEarliestYearRead(currentId);
                if (earliest != null && earliest < year) {
                    errors.add("publicationYear", "A reading of this book has year read " + earliest
                            + "; publication year cannot be later");
                }
            }
        }

        String form = FieldErrors.clean(request.form());
        if (form != null && !Vocabulary.FORMS.contains(form)) {
            errors.add("form", "Choose a form from the list");
        }
        String mode = FieldErrors.clean(request.mode());
        if (mode != null && !Vocabulary.MODES.contains(mode)) {
            errors.add("mode", "Choose a mode of expression from the list");
        }
        String content = FieldErrors.clean(request.content());
        if (content != null && !Vocabulary.CONTENTS.contains(content)) {
            errors.add("content", "Choose a content type from the list");
        }

        List<Theme> chosenThemes = pick(request.themeIds(), themes.findAllById(safe(request.themeIds())),
                Theme::getId, errors, "themeIds",
                "Choose themes from the existing list", "The same theme was chosen twice");

        errors.throwIfAny();

        book.setTitle(title);
        book.setAuthors(chosenAuthors);
        book.setPublicationYear(year);
        book.setForm(form);
        book.setMode(mode);
        book.setContent(content);
        book.setThemes(chosenThemes);
    }

    private static List<Long> safe(List<Long> ids) {
        return ids == null ? List.of() : ids.stream().filter(id -> id != null).toList();
    }

    /** Resolves ids to existing records, keeping the requested order; rejects unknown or repeated ids. */
    private static <T> List<T> pick(List<Long> ids, List<T> found, Function<T, Long> idOf, FieldErrors errors,
                                    String field, String unknownMessage, String repeatedMessage) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        Map<Long, T> byId = found.stream().collect(Collectors.toMap(idOf, Function.identity()));
        if (ids.stream().anyMatch(id -> id == null || !byId.containsKey(id))) {
            errors.add(field, unknownMessage);
            return List.of();
        }
        if (new HashSet<>(ids).size() != ids.size()) {
            errors.add(field, repeatedMessage);
            return List.of();
        }
        List<T> result = new ArrayList<>();
        ids.forEach(id -> result.add(byId.get(id)));
        return result;
    }
}
