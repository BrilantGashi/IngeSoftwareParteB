package it.unibs.ingsw.visite.model;

/** Utente finale che si iscrive alle visite guidate. */
public final class Fruitore extends Utente {

    public Fruitore(long id, String username, String passwordHash, boolean attivo, boolean cambioPasswordRichiesto) {
        super(id, username, passwordHash, attivo, cambioPasswordRichiesto);
    }

    @Override
    public Ruolo ruolo() {
        return Ruolo.FRUITORE;
    }
}
