package pt.unl.fct.msp.elderlyhealth.model;

public class Parametros {
    private int tensaoSistolicaAlta = 140;
    private int tensaoDiastolicaAlta = 90;
    private int tensaoSistolicaBaixa = 90;
    private int tensaoDiastolicaBaixa = 60;
    private int tensaoSistolicaGrave = 180;
    private int tensaoDiastolicaGrave = 120;
    private int tensaoSistolicaGraveBaixa = 80;
    private int respostaQuedaSegundos = 60;
    private int confirmacaoContactoSegundos = 60;
    private int registoMinutos = 20;
    private int fogaoMinutos = 30;
    private int monitorizacaoHoraInicio = 8;
    private int monitorizacaoHoraFim = 20;
    private int monitorizacaoIntervaloMinutos = 20;
    private boolean simularDispositivos = false;
    private int visitaHoraInicio = 10;
    private int visitaHoraFim = 20;
    private int visitaDuracaoMaximaMinutos = 120;
    private int visitaAntecedenciaMinimaHoras = 2;
    private int visitaMaxDiasAntecedencia = 30;
    private int turnoDuracaoMaximaHoras = 12;

    public Parametros copia() {
        Parametros p = new Parametros();
        p.copiarDe(this);
        return p;
    }

    public void copiarDe(Parametros o) {
        tensaoSistolicaAlta = o.tensaoSistolicaAlta;
        tensaoDiastolicaAlta = o.tensaoDiastolicaAlta;
        tensaoSistolicaBaixa = o.tensaoSistolicaBaixa;
        tensaoDiastolicaBaixa = o.tensaoDiastolicaBaixa;
        tensaoSistolicaGrave = o.tensaoSistolicaGrave;
        tensaoDiastolicaGrave = o.tensaoDiastolicaGrave;
        tensaoSistolicaGraveBaixa = o.tensaoSistolicaGraveBaixa;
        respostaQuedaSegundos = o.respostaQuedaSegundos;
        confirmacaoContactoSegundos = o.confirmacaoContactoSegundos;
        registoMinutos = o.registoMinutos;
        fogaoMinutos = o.fogaoMinutos;
        monitorizacaoHoraInicio = o.monitorizacaoHoraInicio;
        monitorizacaoHoraFim = o.monitorizacaoHoraFim;
        monitorizacaoIntervaloMinutos = o.monitorizacaoIntervaloMinutos;
        simularDispositivos = o.simularDispositivos;
        visitaHoraInicio = o.visitaHoraInicio;
        visitaHoraFim = o.visitaHoraFim;
        visitaDuracaoMaximaMinutos = o.visitaDuracaoMaximaMinutos;
        visitaAntecedenciaMinimaHoras = o.visitaAntecedenciaMinimaHoras;
        visitaMaxDiasAntecedencia = o.visitaMaxDiasAntecedencia;
        turnoDuracaoMaximaHoras = o.turnoDuracaoMaximaHoras;
    }

    public int getTensaoSistolicaAlta() {
        return tensaoSistolicaAlta;
    }

    public void setTensaoSistolicaAlta(int tensaoSistolicaAlta) {
        this.tensaoSistolicaAlta = tensaoSistolicaAlta;
    }

    public int getTensaoDiastolicaAlta() {
        return tensaoDiastolicaAlta;
    }

    public void setTensaoDiastolicaAlta(int tensaoDiastolicaAlta) {
        this.tensaoDiastolicaAlta = tensaoDiastolicaAlta;
    }

    public int getTensaoSistolicaBaixa() {
        return tensaoSistolicaBaixa;
    }

    public void setTensaoSistolicaBaixa(int tensaoSistolicaBaixa) {
        this.tensaoSistolicaBaixa = tensaoSistolicaBaixa;
    }

    public int getTensaoDiastolicaBaixa() {
        return tensaoDiastolicaBaixa;
    }

    public void setTensaoDiastolicaBaixa(int tensaoDiastolicaBaixa) {
        this.tensaoDiastolicaBaixa = tensaoDiastolicaBaixa;
    }

    public int getTensaoSistolicaGrave() {
        return tensaoSistolicaGrave;
    }

    public void setTensaoSistolicaGrave(int tensaoSistolicaGrave) {
        this.tensaoSistolicaGrave = tensaoSistolicaGrave;
    }

    public int getTensaoDiastolicaGrave() {
        return tensaoDiastolicaGrave;
    }

    public void setTensaoDiastolicaGrave(int tensaoDiastolicaGrave) {
        this.tensaoDiastolicaGrave = tensaoDiastolicaGrave;
    }

    public int getTensaoSistolicaGraveBaixa() {
        return tensaoSistolicaGraveBaixa;
    }

    public void setTensaoSistolicaGraveBaixa(int tensaoSistolicaGraveBaixa) {
        this.tensaoSistolicaGraveBaixa = tensaoSistolicaGraveBaixa;
    }

    public int getRespostaQuedaSegundos() {
        return respostaQuedaSegundos;
    }

    public void setRespostaQuedaSegundos(int respostaQuedaSegundos) {
        this.respostaQuedaSegundos = respostaQuedaSegundos;
    }

    public int getConfirmacaoContactoSegundos() {
        return confirmacaoContactoSegundos;
    }

    public void setConfirmacaoContactoSegundos(int confirmacaoContactoSegundos) {
        this.confirmacaoContactoSegundos = confirmacaoContactoSegundos;
    }

    public int getRegistoMinutos() {
        return registoMinutos;
    }

    public void setRegistoMinutos(int registoMinutos) {
        this.registoMinutos = registoMinutos;
    }

    public int getFogaoMinutos() {
        return fogaoMinutos;
    }

    public void setFogaoMinutos(int fogaoMinutos) {
        this.fogaoMinutos = fogaoMinutos;
    }

    public int getMonitorizacaoHoraInicio() {
        return monitorizacaoHoraInicio;
    }

    public void setMonitorizacaoHoraInicio(int monitorizacaoHoraInicio) {
        this.monitorizacaoHoraInicio = monitorizacaoHoraInicio;
    }

    public int getMonitorizacaoHoraFim() {
        return monitorizacaoHoraFim;
    }

    public void setMonitorizacaoHoraFim(int monitorizacaoHoraFim) {
        this.monitorizacaoHoraFim = monitorizacaoHoraFim;
    }

    public int getMonitorizacaoIntervaloMinutos() {
        return monitorizacaoIntervaloMinutos;
    }

    public void setMonitorizacaoIntervaloMinutos(int monitorizacaoIntervaloMinutos) {
        this.monitorizacaoIntervaloMinutos = monitorizacaoIntervaloMinutos;
    }

    public boolean isSimularDispositivos() {
        return simularDispositivos;
    }

    public void setSimularDispositivos(boolean simularDispositivos) {
        this.simularDispositivos = simularDispositivos;
    }

    public int getVisitaHoraInicio() {
        return visitaHoraInicio;
    }

    public void setVisitaHoraInicio(int visitaHoraInicio) {
        this.visitaHoraInicio = visitaHoraInicio;
    }

    public int getVisitaHoraFim() {
        return visitaHoraFim;
    }

    public void setVisitaHoraFim(int visitaHoraFim) {
        this.visitaHoraFim = visitaHoraFim;
    }

    public int getVisitaDuracaoMaximaMinutos() {
        return visitaDuracaoMaximaMinutos;
    }

    public void setVisitaDuracaoMaximaMinutos(int visitaDuracaoMaximaMinutos) {
        this.visitaDuracaoMaximaMinutos = visitaDuracaoMaximaMinutos;
    }

    public int getVisitaAntecedenciaMinimaHoras() {
        return visitaAntecedenciaMinimaHoras;
    }

    public void setVisitaAntecedenciaMinimaHoras(int visitaAntecedenciaMinimaHoras) {
        this.visitaAntecedenciaMinimaHoras = visitaAntecedenciaMinimaHoras;
    }

    public int getVisitaMaxDiasAntecedencia() {
        return visitaMaxDiasAntecedencia;
    }

    public void setVisitaMaxDiasAntecedencia(int visitaMaxDiasAntecedencia) {
        this.visitaMaxDiasAntecedencia = visitaMaxDiasAntecedencia;
    }

    public int getTurnoDuracaoMaximaHoras() {
        return turnoDuracaoMaximaHoras;
    }

    public void setTurnoDuracaoMaximaHoras(int turnoDuracaoMaximaHoras) {
        this.turnoDuracaoMaximaHoras = turnoDuracaoMaximaHoras;
    }
}
