package br.edu.unifalmg.readingtracker.web.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ThemeRequest(String name) {
}
