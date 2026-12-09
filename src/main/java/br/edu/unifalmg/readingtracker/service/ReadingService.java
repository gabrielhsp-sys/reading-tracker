package br.edu.unifalmg.readingtracker.service;

import br.edu.unifalmg.readingtracker.domain.Book;
import br.edu.unifalmg.readingtracker.domain.Reading;
import br.edu.unifalmg.readingtracker.domain.Vocabulary;
import br.edu.unifalmg.readingtracker.repository.ReadingRepository;
import br.edu.unifalmg.readingtracker.web.dto.ReadingDto;
import br.edu.unifalmg.readingtracker.web.dto.ReadingRequest;
import br.edu.unifalmg.readingtracker.web.error.ApiException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Year;
import java.util.List;

@Service
public class ReadingService {

    private static final BigDecimal TEN = BigDecimal.TEN;
    private static final BigDecimal TWO = BigDecimal.valueOf(2);

    private final ReadingRepository readings;
    private final BookService bookService;

    public ReadingService(ReadingRepository readings, BookService bookService) {
        this.readings = readings;
        this.bookService = bookService;
    }

    @Transactional(readOnly = true)
    public List<ReadingDto> findAll() {
        return readings.findAll(Sort.by("id")).stream().map(ReadingDto::from).toList();
    }

    @Transactional(readOnly = true)
    public List<ReadingDto> findByBook(Long bookId) {
        bookService.get(bookId); // 404 when the book does not exist
        return readings.findByBookId(bookId).stream().map(ReadingDto::from).toList();
    }

    @Transactional(readOnly = true)
    public ReadingDto findById(Long id) {
        return ReadingDto.from(get(id));
    }

    @Transactional
    public ReadingDto create(Long bookId, ReadingRequest request) {
        Book book = bookService.get(bookId);
        Reading reading = new Reading(book);
        apply(reading, request);
        return ReadingDto.from(readings.save(reading));
    }

    /** The reading stays on its book; a second reading of the same book is a new reading. */
    @Transactional
    public ReadingDto update(Long id, ReadingRequest request) {
        Reading reading = get(id);
        apply(reading, request);
        return ReadingDto.from(reading);
    }

    @Transactional
    public void delete(Long id) {
        readings.delete(get(id));
    }

    private Reading get(Long id) {
        return readings.findById(id).orElseThrow(() -> ApiException.notFound("Reading not found"));
    }

    /** Section 4 rules for a reading (FR-04 / FR-06); on success copies the values into the entity. */
    private void apply(Reading reading, ReadingRequest request) {
        FieldErrors errors = new FieldErrors();
        Integer publicationYear = reading.getBook().getPublicationYear();

        String status = FieldErrors.clean(request.status());
        boolean statusOk = status != null && Vocabulary.STATUSES.contains(status);
        if (status == null) {
            errors.add("status", "Status is required");
        } else if (!statusOk) {
            errors.add("status", "Choose a status from the list");
        }

        Integer yearRead = errors.wholeNumber("yearRead", request.yearRead());
        if (statusOk && Vocabulary.requiresYearRead(status) && yearRead == null && !errors.has("yearRead")) {
            errors.add("yearRead", "Year read is required when status is Read");
        } else if (statusOk && yearRead != null && !Vocabulary.allowsYearRead(status)) {
            errors.add("yearRead", "Year read is only allowed when status is Read or Abandoned");
        } else if (yearRead != null) {
            if (yearRead > Year.now().getValue()) {
                errors.add("yearRead", "Year read cannot be in the future");
            } else if (publicationYear != null && yearRead < publicationYear) {
                errors.add("yearRead", "Year read cannot be earlier than the book's publication year ("
                        + formatYear(publicationYear) + ")");
            }
        }

        BigDecimal grade = request.grade();
        if (grade != null) {
            if (statusOk && !Vocabulary.allowsGrade(status)) {
                errors.add("grade", "Grade is only allowed when status is Read or Abandoned");
            } else if (grade.signum() < 0 || grade.compareTo(TEN) > 0
                    || grade.multiply(TWO).stripTrailingZeros().scale() > 0) {
                errors.add("grade", "Grade must be between 0.0 and 10.0 in steps of 0.5");
            }
        }

        String priority = FieldErrors.clean(request.priority());
        if (priority != null) {
            if (statusOk && !Vocabulary.allowsPriority(status)) {
                errors.add("priority", "Priority is only allowed when status is Want to read");
            } else if (!Vocabulary.PRIORITIES.contains(priority)) {
                errors.add("priority", "Choose a priority from the list");
            }
        }

        String recommendedBy = FieldErrors.clean(request.recommendedBy());
        errors.maxLength("recommendedBy", recommendedBy, FieldErrors.MAX_TEXT);
        String notes = FieldErrors.clean(request.notes());
        errors.maxLength("notes", notes, FieldErrors.MAX_NOTES);

        errors.throwIfAny();

        reading.setStatus(status);
        reading.setYearRead(yearRead);
        reading.setGrade(grade == null ? null : grade.doubleValue());
        reading.setRecommendedBy(recommendedBy);
        reading.setPriority(priority);
        reading.setNotes(notes);
    }

    private static String formatYear(int year) {
        return year < 0 ? (-year) + " BC" : String.valueOf(year);
    }
}
