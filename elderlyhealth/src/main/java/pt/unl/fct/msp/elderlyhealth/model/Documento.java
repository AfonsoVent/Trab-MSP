package pt.unl.fct.msp.elderlyhealth.model;

import java.time.Instant;

public record Documento(Long idosoId, CategoriaDocumento categoria, String nome, long tamanhoBytes,
                        String tipo, Instant carregadoEm, boolean cifrado) {
}
