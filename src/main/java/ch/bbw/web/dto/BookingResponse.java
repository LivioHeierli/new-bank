package ch.bbw.web.dto;

import ch.bbw.Booking;

import java.time.Instant;

/** Eine Buchung für die HTTP-Antwort (Auszahlungen sind negativ). */
public record BookingResponse(Instant date, long amount, String text) {

    public static BookingResponse from(Booking booking) {
        return new BookingResponse(Instant.ofEpochMilli(booking.date()), booking.amount(), booking.text());
    }
}