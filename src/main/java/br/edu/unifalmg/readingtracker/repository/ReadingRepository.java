package br.edu.unifalmg.readingtracker.repository;

import br.edu.unifalmg.readingtracker.domain.Reading;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ReadingRepository extends JpaRepository<Reading, Long> {

    @Query("select r from Reading r where r.book.id = :bookId order by r.id")
    List<Reading> findByBookId(@Param("bookId") Long bookId);

    /** Earliest year read among the readings of a book, or null when none has one. */
    @Query("select min(r.yearRead) from Reading r where r.book.id = :bookId")
    Integer findEarliestYearRead(@Param("bookId") Long bookId);
}
