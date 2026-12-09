package br.edu.unifalmg.readingtracker.repository;

import br.edu.unifalmg.readingtracker.domain.Book;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface BookRepository extends JpaRepository<Book, Long> {

    /** Books that list the given author (used to refuse deleting a linked author). */
    @Query("select b from Book b join b.authors a where a.id = :authorId order by b.id")
    List<Book> findByAuthorId(@Param("authorId") Long authorId);
}
