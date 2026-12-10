package it.unibs.ingsw.visite.app;

import it.unibs.ingsw.visite.i18n.Lingua;
import it.unibs.ingsw.visite.i18n.Messaggi;
import it.unibs.ingsw.visite.io.ImportatoreXml;
import it.unibs.ingsw.visite.service.CifratorePassword;
import it.unibs.ingsw.visite.view.console.TerminaleScriptato;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prove end-to-end: l'applicazione completa (configurazione, database H2 in memoria, servizi, controller
 * e viste) pilotata da un copione di risposte, come farebbe un utente al terminale.
 */
class ApplicazioneTest {

    private static final AtomicInteger CONTATORE = new AtomicInteger();
    private static final Messaggi IT = new Messaggi(Lingua.ITALIANO);
    private static final Messaggi EN = new Messaggi(Lingua.INGLESE);

    private TerminaleScriptato terminale;

    private int esegui(List<String> risposte, Map<String, String> ambiente, String... argomenti) {
        terminale = new TerminaleScriptato(risposte);
        return new Applicazione(ambiente, charset -> terminale, new CifratorePassword(10)).esegui(argomenti);
    }

    private int esegui(List<String> risposte, String... argomenti) {
        return esegui(risposte, Map.of("COLUMNS", "100"), argomenti);
    }

    private static String nuovoDatabase() {
        return "--db-url=jdbc:h2:mem:e2e-" + CONTATORE.incrementAndGet() + ";MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";
    }

    private static List<String> argomenti(String database, String... altri) {
        List<String> tutti = new ArrayList<>(List.of(database, "--no-color", "--ascii"));
        tutti.addAll(List.of(altri));
        return tutti;
    }

    private String uscita() {
        return terminale.uscita();
    }

    private void contiene(String atteso) {
        assertTrue(uscita().contains(atteso), () -> "manca «" + atteso + "» in:\n" + uscita());
    }

    /** Il testo fisso di un messaggio, fino al primo segnaposto. */
    private static String inizio(Messaggi msg, String chiave) {
        String modello = msg.t(chiave);
        int segnaposto = modello.indexOf('{');
        return segnaposto < 0 ? modello : modello.substring(0, segnaposto);
    }

    /** Uscita dal menu (non per fine dell'input), copione consumato, nessuna chiave mancante né errore inatteso. */
    private void sessioneRegolare(int codice, Messaggi lingua) {
        assertEquals(Applicazione.OK, codice, this::uscita);
        assertFalse(terminale.copioneEsaurito(), () -> "il programma ha chiesto più risposte del previsto:\n" + uscita());
        assertEquals(0, terminale.risposteRimaste(), this::uscita);
        assertFalse(uscita().contains("‹"), () -> "testo senza traduzione:\n" + uscita());
        assertFalse(uscita().contains(inizio(IT, "err.inatteso")) || uscita().contains(inizio(EN, "err.inatteso")), this::uscita);
        assertTrue(uscita().stripTrailing().endsWith(lingua.t("app.arrivederci")), this::uscita);
    }

    @Test
    void ilConfiguratoreConsultaIlSistemaEChiudeLeIscrizioni() {
        String db = nuovoDatabase();
        int codice = esegui(List.of(
                        "1", "admin", "admin",   // accesso
                        "2",                     // luoghi e tipi di visita
                        "3",                     // volontari
                        "4", "1",                // visite nello stato «proposta»
                        "5", "s",                // chiusura delle iscrizioni
                        "0", "0"),               // logout, esci
                argomenti(db, "--demo", "--lang=it", "--today=2026-12-10").toArray(String[]::new));
        sessioneRegolare(codice, IT);
        contiene(IT.t("consulta.luoghi_tipi.titolo"));
        contiene("Castello di Brescia");
        contiene("Santa Giulia:");
        contiene("mrossi");
        contiene(inizio(IT, "ciclo.iscrizioni_chiuse"));
        contiene(IT.t("enum.fase.raccolta_disponibilita"));
    }

    @Test
    void ilFruitoreSiIscriveEDisdice() {
        int codice = esegui(List.of(
                        "1", "anna", "anna",
                        "1", "1", "2", "s",      // iscrizione alla prima visita prenotabile, 2 persone
                        "3",                     // le mie iscrizioni
                        "4", "1", "s",           // disdetta
                        "0", "0"),
                argomenti(nuovoDatabase(), "--demo", "--lang=it", "--today=2026-12-10").toArray(String[]::new));
        sessioneRegolare(codice, IT);
        contiene(IT.t("fruitore.prenota.fatto"));
        contiene("VG-");
        contiene(inizio(IT, "fruitore.disdici.fatto"));
    }

    @Test
    void ilVolontarioConsultaVisiteETipi() {
        int codice = esegui(List.of("1", "mrossi", "mrossi", "1", "2", "3", "0", "0"),
                argomenti(nuovoDatabase(), "--demo", "--lang=it", "--today=2026-12-10").toArray(String[]::new));
        sessioneRegolare(codice, IT);
        contiene("Il Capitolium e il Teatro");
    }

    @Test
    void inIngleseConCambioDiLinguaDuranteLaSessione() {
        int codice = esegui(List.of(
                        "1", "admin", "admin",
                        "2",                     // places and tour types
                        "10", "1",               // language → Italiano
                        "2",                     // luoghi e tipi di visita
                        "0", "0"),
                argomenti(nuovoDatabase(), "--demo", "--lang=en", "--today=2026-12-10").toArray(String[]::new));
        sessioneRegolare(codice, IT);
        String uscita = uscita();
        int inglese = uscita.indexOf(EN.t("consulta.luoghi_tipi.titolo"));
        int italiano = uscita.indexOf(IT.t("consulta.luoghi_tipi.titolo"));
        assertTrue(inglese >= 0 && italiano > inglese, uscita);
        contiene("Nov – Feb");
        contiene(IT.t("lingua.impostata", "Italiano"));
    }

    @Test
    void primoAvvioSceltaDellaLinguaImportXmlERiavvio(@TempDir Path cartella) throws IOException {
        Path xml = cartella.resolve("corpo dati.xml");
        try (InputStream in = ImportatoreXml.class.getResourceAsStream(ImportatoreXml.RISORSA_DEMO)) {
            Files.copy(in, xml);
        }
        String db = nuovoDatabase();
        int codice = esegui(List.of(
                        "2",                                 // lingua all'avvio: English
                        "1", "admin", "admin",               // primo accesso
                        "secret1", "secret1",                // nuova password obbligatoria
                        "2", "\"" + xml + "\"", "y",         // importa da XML e conferma
                        "0", "0"),
                argomenti(db, "--today=2026-12-20").toArray(String[]::new));
        sessioneRegolare(codice, EN);
        contiene("Lingua · Language");
        contiene(EN.t("setup.completata"));
        contiene("March 2027");

        // riavvio sullo stesso database: dati e nuova password sono stati salvati
        codice = esegui(List.of("1", "admin", "secret1", "3", "0", "0"),
                argomenti(db, "--lang=en", "--today=2026-12-20").toArray(String[]::new));
        sessioneRegolare(codice, EN);
        contiene("lbianchi");
        assertFalse(uscita().contains(EN.t("setup.completata")));
    }

    @Test
    void laFineDellInputChiudeLApplicazioneSenzaErrori() {
        int codice = esegui(List.of("1", "admin"),
                argomenti(nuovoDatabase(), "--demo", "--lang=it", "--today=2026-12-10").toArray(String[]::new));
        assertEquals(Applicazione.OK, codice);
        assertTrue(terminale.copioneEsaurito());
        assertTrue(uscita().stripTrailing().endsWith(IT.t("app.arrivederci")), this::uscita);
    }

    @Test
    void opzioniDiRigaDiComando() {
        assertEquals(Applicazione.OK, esegui(List.of(), "--help", "--lang=en"));
        contiene("--demo");
        contiene("--db-url");
        assertEquals(Applicazione.OK, esegui(List.of(), "--version"));
        assertEquals("visite-guidate " + Versione.corrente(), uscita().strip());
        assertEquals(Applicazione.ERRORE_CONFIGURAZIONE, esegui(List.of(), Map.of("VISITE_LANG", "it"), "--bogus"));
        contiene(IT.t("err.cli.opzione_sconosciuta", "--bogus"));
        contiene(IT.t("cli.vedi_aiuto"));
    }
}
