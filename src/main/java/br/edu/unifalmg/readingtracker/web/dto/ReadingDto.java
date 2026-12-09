package br.edu.unifalmg.readingtracker.web.dto;

import br.edu.unifalmg.readingtracker.domain.Reading;

/** Same shape as a reading in seed.json. */
public record ReadingDto(Long id, Long bookId, String status, Integer yearRead, Double grade,
                         String recommendedBy, String priority, String notes) {

    public static ReadingDto from(Reading reading) {
        return new ReadingDto(
                reading.getId(),
                reading.getBook().getId(),
                reading.getStatus(),
                reading.getYearRead(),
                reading.getGrade(),
                reading.getRecommendedBy(),
                reading.getPriority(),
                reading.getNotes());
    }
}
