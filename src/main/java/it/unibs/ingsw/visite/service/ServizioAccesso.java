package it.unibs.ingsw.visite.service;

import it.unibs.ingsw.visite.model.Configuratore;
import it.unibs.ingsw.visite.model.EccezioneDominio;
import it.unibs.ingsw.visite.model.Fruitore;
import it.unibs.ingsw.visite.model.Sistema;
import it.unibs.ingsw.visite.model.Utente;
import it.unibs.ingsw.visite.model.Validazione;
import it.unibs.ingsw.visite.persistence.Persistenza;

import java.util.Optional;

/** Casi d'uso legati agli account: accesso, registrazione dei fruitori, cambio password. */
public final class ServizioAccesso {

    /** Credenziali del primo configuratore, da cambiare al primo accesso. */
    public static final String USERNAME_INIZIALE = "admin";
    public static final String PASSWORD_INIZIALE = "admin";

    public static final int MIN_PASSWORD = 4;
    public static final int MAX_PASSWORD = 64;

    private final Sistema sistema;
    private final Persistenza persistenza;
    private final CifratorePassword cifratore;

    public ServizioAccesso(Sistema sistema, Persistenza persistenza, CifratorePassword cifratore) {
        this.sistema = sistema;
        this.persistenza = persistenza;
        this.cifratore = cifratore;
    }

    /**
     * Al primo avvio (nessun configuratore) crea il configuratore con le credenziali iniziali.
     *
     * @param credenzialiDefinitive se falso (normale) al primo accesso verrà chiesta una nuova password
     * @return vero se l'account è stato creato
     */
    public boolean creaConfiguratoreIniziale(boolean credenzialiDefinitive) {
        if (!sistema.utenti().configuratori().isEmpty() || sistema.utenti().esiste(USERNAME_INIZIALE)) {
            return false;
        }
        Configuratore admin = new Configuratore(0, USERNAME_INIZIALE, cifratore.cifra(PASSWORD_INIZIALE),
                true, !credenzialiDefinitive);
        persistenza.database().inTransazione(c -> persistenza.utenti().inserisci(c, admin));
        sistema.utenti().aggiungi(admin);
        return true;
    }

    /** @throws EccezioneDominio se le credenziali sono errate o l'utente è stato disattivato */
    public Utente accedi(String username, String password) {
        Optional<Utente> trovato = sistema.utenti().trova(username);
        if (trovato.isEmpty() || !cifratore.verifica(password, trovato.get().passwordHash())) {
            throw new EccezioneDominio("err.accesso.credenziali_errate");
        }
        if (!trovato.get().attivo()) {
            throw new EccezioneDominio("err.accesso.utente_disattivato");
        }
        return trovato.get();
    }

    /** Un fruitore si registra in autonomia scegliendo le proprie credenziali. */
    public Fruitore registraFruitore(String username, String password) {
        String u = Validazione.username(username);
        sistema.utenti().verificaUsernameLibero(u);
        validaPassword(password);
        Fruitore fruitore = new Fruitore(0, u, cifratore.cifra(password), true, false);
        persistenza.database().inTransazione(c -> persistenza.utenti().inserisci(c, fruitore));
        sistema.utenti().aggiungi(fruitore);
        return fruitore;
    }

    /** Un configuratore crea l'account di un altro configuratore, che sceglierà la password al primo accesso. */
    public Configuratore creaConfiguratore(String username, String passwordIniziale) {
        String u = Validazione.username(username);
        sistema.utenti().verificaUsernameLibero(u);
        validaPassword(passwordIniziale);
        Configuratore nuovo = new Configuratore(0, u, cifratore.cifra(passwordIniziale), true, true);
        persistenza.database().inTransazione(c -> persistenza.utenti().inserisci(c, nuovo));
        sistema.utenti().aggiungi(nuovo);
        return nuovo;
    }

    public void verificaPasswordAttuale(Utente utente, String password) {
        if (!cifratore.verifica(password, utente.passwordHash())) {
            throw new EccezioneDominio("err.password.attuale_errata");
        }
    }

    /** @post !utente.cambioPasswordRichiesto() */
    public void cambiaPassword(Utente utente, String nuova) {
        validaPassword(nuova);
        if (cifratore.verifica(nuova, utente.passwordHash())) {
            throw new EccezioneDominio("err.password.uguale");
        }
        String hash = cifratore.cifra(nuova);
        persistenza.database().inTransazione(c -> persistenza.utenti().aggiornaPassword(c, utente, hash, false));
        utente.impostaPassword(hash, false);
        assert !utente.cambioPasswordRichiesto();
    }

    public static void validaPassword(String password) {
        if (password == null || password.length() < MIN_PASSWORD || password.length() > MAX_PASSWORD) {
            throw new EccezioneDominio("err.password.lunghezza", MIN_PASSWORD, MAX_PASSWORD);
        }
        if (!password.equals(password.strip())) {
            throw new EccezioneDominio("err.password.spazi");
        }
    }
}
