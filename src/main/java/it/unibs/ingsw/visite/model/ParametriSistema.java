package it.unibs.ingsw.visite.model;

/** Parametri generali del sistema impostati dal configuratore. */
public record ParametriSistema(int maxPersonePerIscrizione) {

    public static final int LIMITE_MAX_PERSONE = 50;

    public ParametriSistema {
        if (maxPersonePerIscrizione < 1 || maxPersonePerIscrizione > LIMITE_MAX_PERSONE) {
            throw new EccezioneDominio("err.parametri.max_persone", 1, LIMITE_MAX_PERSONE);
        }
    }
}
