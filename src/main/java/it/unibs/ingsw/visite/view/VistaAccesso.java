package it.unibs.ingsw.visite.view;

import it.unibs.ingsw.visite.i18n.Lingua;
import it.unibs.ingsw.visite.model.CicloMensile;
import it.unibs.ingsw.visite.model.EccezioneDominio;
import it.unibs.ingsw.visite.model.Utente;
import it.unibs.ingsw.visite.model.Validazione;
import it.unibs.ingsw.visite.view.console.Allineamento;
import it.unibs.ingsw.visite.view.console.Console;
import it.unibs.ingsw.visite.view.console.Testo;

import java.time.LocalDate;
import java.util.List;

/** Schermate di benvenuto, scelta della lingua, accesso, registrazione e cambio password. */
public final class VistaAccesso extends VistaBase {

    public record Credenziali(String username, String password) {
    }

    public VistaAccesso(Console console) {
        super(console);
    }

    public void insegna() {
        console.insegna();
    }

    public void benvenuto(String versione, String database, LocalDate oggi) {
        console.riga();
        console.scrivi(stile().grassetto(t("app.sottotitolo", versione)));
        console.scrivi(stile().attenuato(t("app.dettagli", Testo.maiuscolaIniziale(msg().dataLunga(oggi)), database)));
    }

    /** La scelta della lingua è sempre bilingue, perché l'utente potrebbe non capire quella corrente. */
    public Lingua scegliLingua() {
        console.sezione("Lingua · Language");
        Lingua[] lingue = Lingua.values();
        for (int i = 0; i < lingue.length; i++) {
            console.scrivi(Console.MARGINE + stile().cianoGrassetto(Integer.toString(i + 1)) + "  " + lingue[i].nomeNativo());
        }
        int scelta = console.chiediIntero("Scelta / Choice:", 1, lingue.length);
        return lingue[scelta - 1];
    }

    public void linguaImpostata(Lingua lingua) {
        successo("lingua.impostata", lingua.nomeNativo());
    }

    public Credenziali chiediCredenziali() {
        console.sezione(t("accesso.titolo"));
        String username = console.chiediTesto(t("accesso.username"));
        String password = console.chiediPassword(t("accesso.password"));
        return new Credenziali(username, password);
    }

    public Credenziali chiediRegistrazione() {
        console.sezione(t("registrazione.titolo"));
        nota("registrazione.regole", Validazione.MIN_USERNAME, Validazione.MAX_USERNAME, Validazione.MIN_PASSWORD);
        nota("input.suggerimento_annulla");
        String username = console.chiediTesto(t("accesso.username"));
        return new Credenziali(username, chiediNuovaPassword());
    }

    /**
     * Chiede la nuova password, controllandola subito, poi la fa ripetere finché le due
     * digitazioni coincidono.
     */
    public String chiediNuovaPassword() {
        while (true) {
            String password = console.chiediPassword(t("password.nuova"));
            try {
                Validazione.password(password);
            } catch (EccezioneDominio e) {
                errore(e);
                continue;
            }
            String conferma = console.chiediPassword(t("password.conferma"));
            if (password.equals(conferma)) {
                return password;
            }
            console.errore(t("err.password.non_coincidono"));
        }
    }

    public String chiediPasswordAttuale() {
        console.sezione(t("password.titolo"));
        nota("input.suggerimento_annulla");
        return console.chiediPassword(t("password.attuale"));
    }

    public void accessoRiuscito(Utente utente) {
        console.riga();
        successo("accesso.benvenuto", utente.username(), utente.ruolo());
    }

    public void disconnesso(Utente utente) {
        console.riga();
        info("accesso.disconnesso", utente.username());
    }

    public void primoAccesso() {
        avviso("accesso.primo_accesso", Validazione.MIN_PASSWORD);
    }

    public void registrazioneCompletata(Utente utente) {
        successo("registrazione.completata", utente.username());
    }

    public void passwordCambiata() {
        successo("password.cambiata");
    }

    public void sistemaNonConfigurato() {
        avviso("accesso.sistema_non_configurato");
    }

    public void credenzialiIniziali(String username, String password) {
        info("accesso.credenziali_iniziali", username, password);
    }

    /** Riquadro con gli account dello scenario dimostrativo. */
    public void accountDimostrativi(String configuratore, List<String> volontari, List<String> fruitori) {
        int colonna = List.of("demo.account.configuratore", "demo.account.volontari", "demo.account.fruitori").stream()
                .mapToInt(k -> Testo.larghezza(t(k))).max().orElse(0);
        console.riga();
        console.riquadro(t("demo.account.titolo"), List.of(
                etichettaAllineata("demo.account.configuratore", colonna) + configuratore,
                etichettaAllineata("demo.account.volontari", colonna) + String.join(", ", volontari),
                etichettaAllineata("demo.account.fruitori", colonna) + String.join(", ", fruitori),
                "",
                stile().attenuato(t("demo.account.password"))));
    }

    private String etichettaAllineata(String chiave, int colonna) {
        return stile().attenuato(Testo.adatta(t(chiave), colonna, Allineamento.SINISTRA, "")) + "  ";
    }

    public void preparazioneDemo() {
        info("demo.preparazione");
    }

    public void cicloRiallineato(CicloMensile ciclo) {
        avviso("app.ciclo_riallineato", ciclo.meseDisponibilita());
    }

    public void statiAggiornati(int quante) {
        if (quante > 0) {
            info("app.stati_aggiornati", msg().plurale("conteggio.visite", quante));
        }
    }

    public void arrivederci() {
        console.riga();
        console.scrivi(stile().grassetto(t("app.arrivederci")));
        console.riga();
    }
}
