package pt.unl.fct.msp.elderlyhealth.model;

public enum Papel {
    FAMILIAR,
    IDOSO,
    ENFERMEIRO,
    ADMIN,
    TECNICO,
    SEGURANCA;

    public boolean isEquipa() {
        return this != FAMILIAR && this != IDOSO;
    }

    public boolean isClinico() {
        return this == ENFERMEIRO || this == ADMIN;
    }

    public boolean isUtente() {
        return this == FAMILIAR || this == IDOSO;
    }
}
