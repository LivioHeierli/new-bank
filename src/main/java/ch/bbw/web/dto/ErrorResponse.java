package ch.bbw.web.dto;

/** Einheitlicher Fehlerkörper: { "error": "message" }. */
public record ErrorResponse(String error) {
}