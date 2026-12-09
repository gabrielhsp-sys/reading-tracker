package br.edu.unifalmg.readingtracker.service;

import br.edu.unifalmg.readingtracker.domain.Author;
import br.edu.unifalmg.readingtracker.domain.Book;
import br.edu.unifalmg.readingtracker.domain.Country;
import br.edu.unifalmg.readingtracker.repository.AuthorRepository;
import br.edu.unifalmg.readingtracker.repository.BookRepository;
import br.edu.unifalmg.readingtracker.repository.CountryRepository;
import br.edu.unifalmg.readingtracker.web.dto.AuthorDto;
import br.edu.unifalmg.readingtracker.web.dto.AuthorRequest;
import br.edu.unifalmg.readingtracker.web.error.ApiException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class AuthorService {

    private final AuthorRepository authors;
    private final CountryRepository countries;
    private final BookRepository books;

    public AuthorService(AuthorRepository authors, CountryRepository countries, BookRepository books) {
        this.authors = authors;
        this.countries = countries;
        this.books = books;
    }

    @Transactional(readOnly = true)
    public List<AuthorDto> findAll() {
        return authors.findAll(Sort.by("id")).stream().map(AuthorDto::from).toList();
    }

    @Transactional(readOnly = true)
    public AuthorDto findById(Long id) {
        return AuthorDto.from(get(id));
    }

    @Transactional
    public AuthorDto create(AuthorRequest request) {
        Author author = new Author();
        apply(author, request, null);
        return AuthorDto.from(authors.save(author));
    }

    @Transactional
    public AuthorDto update(Long id, AuthorRequest request) {
        Author author = get(id);
        apply(author, request, id);
        return AuthorDto.from(author);
    }

    /** An author linked to a book cannot be deleted: 409 naming the books. */
    @Transactional
    public void delete(Long id) {
        Author author = get(id);
        List<Book> linked = books.findByAuthorId(id);
        if (!linked.isEmpty()) {
            String titles = linked.stream().map(Book::getTitle).collect(Collectors.joining(", "));
            throw ApiException.conflict("Author is linked to " + linked.size()
                    + (linked.size() == 1 ? " book: " : " books: ") + titles);
        }
        authors.delete(author);
    }

    Author get(Long id) {
        return authors.findById(id).orElseThrow(() -> ApiException.notFound("Author not found"));
    }

    /** Section 4 rules for an author; on success copies the values into the entity. */
    private void apply(Author author, AuthorRequest request, Long currentId) {
        FieldErrors errors = new FieldErrors();
        LocalDate today = LocalDate.now();

        String name = FieldErrors.clean(request.name());
        if (name == null) {
            errors.add("name", "Name is required");
        }
        errors.maxLength("name", name, FieldErrors.MAX_TEXT);

        Country country = null;
        if (request.countryId() != null) {
            country = countries.findById(request.countryId()).orElse(null);
            if (country == null) {
                errors.add("countryId", "Choose a country from the list");
            }
        }

        LocalDate birth = errors.date("birthDate", request.birthDate());
        boolean birthOk = birth != null;
        if (birth != null && birth.isAfter(today)) {
            errors.add("birthDate", "Birth date cannot be in the future");
            birthOk = false;
        }
        LocalDate death = errors.date("deathDate", request.deathDate());
        if (death != null && death.isAfter(today)) {
            errors.add("deathDate", "Death date cannot be in the future");
        } else if (death != null && birthOk && !death.isAfter(birth)) {
            errors.add("deathDate", "Death date must be after the birth date");
        }
        errors.throwIfAny();

        boolean duplicate = currentId == null
                ? authors.existsByNameIgnoreCase(name)
                : authors.existsByNameIgnoreCaseAndIdNot(name, currentId);
        if (duplicate) {
            throw ApiException.conflict("An author with this name already exists");
        }

        author.setName(name);
        author.setCountry(country);
        author.setBirthDate(birth);
        author.setDeathDate(death);
    }
}
