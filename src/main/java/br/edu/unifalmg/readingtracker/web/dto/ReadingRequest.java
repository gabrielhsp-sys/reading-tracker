package br.edu.unifalmg.readingtracker.web.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;

/** The book comes from the URL (POST /api/books/{id}/readings) or from the stored reading (PUT). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ReadingRequest(String status, BigDecimal yearRead, BigDecimal grade,
                             String recommendedBy, String priority, String notes) {
}
