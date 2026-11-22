package pt.unl.fct.msp.elderlyhealth.dto;

import java.time.LocalDateTime;

public record EstadoMonitorizacao(boolean ativa, boolean simulacao, int horaInicio, int horaFim, int intervaloMinutos,
                                  LocalDateTime ultimaRonda, LocalDateTime proximaRonda) {
}
