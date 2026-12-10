package it.unibs.ingsw.visite.model;

/** Utente che configura il sistema e gestisce il ciclo mensile del piano delle visite. */
public final class Configuratore extends Utente {

    public Configuratore(long id, String username, String passwordHash, boolean attivo, boolean cambioPasswordRichiesto) {
        super(id, username, passwordHash, attivo, cambioPasswordRichiesto);
    }

    @Override
    public Ruolo ruolo() {
        return Ruolo.CONFIGURATORE;
    }
}
