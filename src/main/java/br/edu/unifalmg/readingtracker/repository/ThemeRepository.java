package br.edu.unifalmg.readingtracker.repository;

import br.edu.unifalmg.readingtracker.domain.Theme;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ThemeRepository extends JpaRepository<Theme, Long> {

    boolean existsByNameIgnoreCase(String name);
}
