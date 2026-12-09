package br.edu.unifalmg.readingtracker.repository;

import br.edu.unifalmg.readingtracker.domain.Country;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CountryRepository extends JpaRepository<Country, Long> {
}
