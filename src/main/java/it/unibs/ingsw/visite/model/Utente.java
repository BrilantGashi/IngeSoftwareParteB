package it.unibs.ingsw.visite.model;

import java.util.Objects;

/**
 * Utente del sistema. La gerarchia è chiusa: ogni utente è un configuratore, un volontario o un fruitore.
 * La password non è mai memorizzata in chiaro: l'utente conosce solo l'hash.
 */
public abstract sealed class Utente extends Entita permits Configuratore, Volontario, Fruitore {

    private final String username;
    private String passwordHash;
    private boolean attivo;
    private boolean cambioPasswordRichiesto;

    protected Utente(long id, String username, String passwordHash, boolean attivo, boolean cambioPasswordRichiesto) {
        super(id);
        this.username = Validazione.username(username);
        this.passwordHash = Objects.requireNonNull(passwordHash, "passwordHash");
        this.attivo = attivo;
        this.cambioPasswordRichiesto = cambioPasswordRichiesto;
    }

    /** Creator: costruisce l'utente della sottoclasse corrispondente al ruolo. */
    public static Utente crea(Ruolo ruolo, long id, String username, String passwordHash,
                              boolean attivo, boolean cambioPasswordRichiesto) {
        return switch (ruolo) {
            case CONFIGURATORE -> new Configuratore(id, username, passwordHash, attivo, cambioPasswordRichiesto);
            case VOLONTARIO -> new Volontario(id, username, passwordHash, attivo, cambioPasswordRichiesto);
            case FRUITORE -> new Fruitore(id, username, passwordHash, attivo, cambioPasswordRichiesto);
        };
    }

    public abstract Ruolo ruolo();

    public String username() {
        return username;
    }

    public String passwordHash() {
        return passwordHash;
    }

    public boolean attivo() {
        return attivo;
    }

    /** Vero se al prossimo accesso l'utente deve scegliere una nuova password (es. credenziali iniziali). */
    public boolean cambioPasswordRichiesto() {
        return cambioPasswordRichiesto;
    }

    public void impostaPassword(String nuovoHash, boolean cambioRichiesto) {
        this.passwordHash = Objects.requireNonNull(nuovoHash, "nuovoHash");
        this.cambioPasswordRichiesto = cambioRichiesto;
    }

    public void disattiva() {
        this.attivo = false;
    }

    @Override
    public String toString() {
        return username;
    }
}
