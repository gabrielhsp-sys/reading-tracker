package br.edu.unifalmg.readingtracker.seed;

import br.edu.unifalmg.readingtracker.domain.Author;
import br.edu.unifalmg.readingtracker.domain.Book;
import br.edu.unifalmg.readingtracker.domain.Country;
import br.edu.unifalmg.readingtracker.domain.Reading;
import br.edu.unifalmg.readingtracker.domain.Theme;
import br.edu.unifalmg.readingtracker.repository.AuthorRepository;
import br.edu.unifalmg.readingtracker.repository.BookRepository;
import br.edu.unifalmg.readingtracker.repository.CountryRepository;
import br.edu.unifalmg.readingtracker.repository.ReadingRepository;
import br.edu.unifalmg.readingtracker.repository.ThemeRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Loads src/main/resources/seed.json into the database.
 * Seed ids are never copied: the database generates new ids, and a Map from each seed id to the
 * saved entity turns references such as a book's authorIds into the saved Author objects.
 */
@Service
public class SeedService {

    private static final Logger log = LoggerFactory.getLogger(SeedService.class);
    private static final String SEED_FILE = "seed.json";

    private final ObjectMapper mapper;
    private final CountryRepository countries;
    private final ThemeRepository themes;
    private final AuthorRepository authors;
    private final BookRepository books;
    private final ReadingRepository readings;

    public SeedService(ObjectMapper mapper, CountryRepository countries, ThemeRepository themes,
                       AuthorRepository authors, BookRepository books, ReadingRepository readings) {
        this.mapper = mapper;
        this.countries = countries;
        this.themes = themes;
        this.authors = authors;
        this.books = books;
        this.readings = readings;
    }

    /** True when there is nothing in the database yet (first run). */
    @Transactional(readOnly = true)
    public boolean isDatabaseEmpty() {
        return countries.count() == 0 && authors.count() == 0 && books.count() == 0;
    }

    /** Inserts in this order: countries, themes, authors, books, readings. */
    @Transactional
    public void load() {
        SeedData seed = read();

        Map<Long, Country> countryById = new HashMap<>();
        for (SeedData.CountryRow row : list(seed.countries())) {
            countryById.put(row.id(), countries.save(new Country(row.name())));
        }

        Map<Long, Theme> themeById = new HashMap<>();
        for (SeedData.ThemeRow row : list(seed.themes())) {
            themeById.put(row.id(), themes.save(new Theme(row.name())));
        }

        Map<Long, Author> authorById = new HashMap<>();
        for (SeedData.AuthorRow row : list(seed.authors())) {
            Author author = new Author();
            author.setName(row.name());
            author.setCountry(row.countryId() == null ? null : countryById.get(row.countryId()));
            author.setBirthDate(row.birthDate() == null ? null : LocalDate.parse(row.birthDate()));
            author.setDeathDate(row.deathDate() == null ? null : LocalDate.parse(row.deathDate()));
            authorById.put(row.id(), authors.save(author));
        }

        Map<Long, Book> bookById = new HashMap<>();
        for (SeedData.BookRow row : list(seed.books())) {
            Book book = new Book();
            book.setTitle(row.title());
            book.setAuthors(list(row.authorIds()).stream().map(authorById::get).toList());
            book.setPublicationYear(row.publicationYear());
            book.setForm(row.form());
            book.setMode(row.mode());
            book.setContent(row.content());
            book.setThemes(list(row.themeIds()).stream().map(themeById::get).toList());
            bookById.put(row.id(), books.save(book));
        }

        for (SeedData.ReadingRow row : list(seed.readings())) {
            Reading reading = new Reading(bookById.get(row.bookId()));
            reading.setStatus(row.status());
            reading.setYearRead(row.yearRead());
            reading.setGrade(row.grade());
            reading.setRecommendedBy(row.recommendedBy());
            reading.setPriority(row.priority());
            reading.setNotes(row.notes());
            readings.save(reading);
        }

        log.info("Seed loaded: {} countries, {} themes, {} authors, {} books, {} readings",
                countryById.size(), themeById.size(), authorById.size(), bookById.size(), list(seed.readings()).size());
    }

    /** FR-07 Reset data: deletes everything and loads the seed again (ids keep growing, as expected). */
    @Transactional
    public void reset() {
        readings.deleteAllInBatch();
        books.deleteAll(); // one by one, so the book_author / book_theme rows go too
        books.flush();
        authors.deleteAllInBatch();
        themes.deleteAllInBatch();
        countries.deleteAllInBatch();
        load();
    }

    private SeedData read() {
        try (InputStream in = new ClassPathResource(SEED_FILE).getInputStream()) {
            return mapper.readValue(in, SeedData.class);
        } catch (IOException ex) {
            throw new UncheckedIOException("Could not read " + SEED_FILE, ex);
        }
    }

    private static <T> List<T> list(List<T> values) {
        return values == null ? List.of() : values;
    }
}
