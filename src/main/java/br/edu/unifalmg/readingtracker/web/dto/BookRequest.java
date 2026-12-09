package br.edu.unifalmg.readingtracker.web.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;
import java.util.List;

/** The year is read as a number of any kind so that 1866.5 is reported as "not a whole number". */
@JsonIgnoreProperties(ignoreUnknown = true)
public record BookRequest(String title, List<Long> authorIds, BigDecimal publicationYear,
                          String form, String mode, String content, List<Long> themeIds) {
}
