package pt.unl.fct.msp.elderlyhealth.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public final class Tempo {
    public static final ZoneId ZONA = ZoneId.of("Europe/Lisbon");
    public static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZONA);
    public static final DateTimeFormatter LOCAL = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private Tempo() {
    }

    public static LocalDateTime agora(Clock clock) {
        return LocalDateTime.ofInstant(clock.instant(), ZONA);
    }

    public static LocalDate hoje(Clock clock) {
        return agora(clock).toLocalDate();
    }
}
