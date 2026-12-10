package it.unibs.ingsw.visite.service;

import it.unibs.ingsw.visite.io.ImportatoreXml;
import it.unibs.ingsw.visite.model.CicloMensile;
import it.unibs.ingsw.visite.model.EccezioneDominio;
import it.unibs.ingsw.visite.model.EffettiRimozione;
import it.unibs.ingsw.visite.model.FaseCiclo;
import it.unibs.ingsw.visite.model.Fruitore;
import it.unibs.ingsw.visite.model.Iscrizione;
import it.unibs.ingsw.visite.model.Luogo;
import it.unibs.ingsw.visite.model.StatoVisita;
import it.unibs.ingsw.visite.model.Utente;
import it.unibs.ingsw.visite.model.Visita;
import it.unibs.ingsw.visite.model.Volontario;
import it.unibs.ingsw.visite.persistence.Database;
import it.unibs.ingsw.visite.persistence.Persistenza;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Casi d'uso completi sui servizi applicativi con un vero database (H2 in memoria): ogni modifica deve
 * sopravvivere a un "riavvio", cioè a una nuova lettura del sistema dal database.
 * Le stesse prove girano anche su MySQL con {@link ServiziMySqlTest}.
 */
class ServiziIntegrazioneTest {

    private static final AtomicInteger CONTATORE = new AtomicInteger();
    private static final CifratorePassword CIFRATORE = new CifratorePassword(1_000);
    private static final LocalDate OGGI = LocalDate.of(2026, 12, 10);

    private String url;

    @BeforeEach
    void nuovoDatabase() {
        url = nuovoUrl(CONTATORE.incrementAndGet());
    }

    /** Un database vuoto, diverso per ogni prova. */
    protected String nuovoUrl(int numero) {
        return "jdbc:h2:mem:servizi-" + numero + ";MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";
    }

    protected String utente() {
        return "sa";
    }

    protected String password() {
        return "";
    }

    /** Come all'avvio dell'applicazione: schema, caricamento, servizi, primo configuratore. */
    private Servizi avvia(LocalDate oggi) {
        Persistenza persistenza = new Persistenza(new Database(url, utente(), password()));
        persistenza.prepara();
        Clock orologio = Clock.fixed(oggi.atTime(9, 30).toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
        Servizi servizi = Servizi.crea(persistenza.carica(), persistenza, CIFRATORE, orologio);
        servizi.accesso().creaConfiguratoreIniziale(true);
        return servizi;
    }

    private Servizi demo() {
        Servizi servizi = avvia(OGGI);
        new ScenarioDemo(servizi).popola(new ImportatoreXml().datiDimostrativi());
        return servizi;
    }

    /** Descrizione testuale e ordinata di tutto lo stato, per confrontare il sistema prima e dopo un riavvio. */
    private static List<String> fotografia(Servizi s) {
        List<String> righe = new ArrayList<>();
        righe.add("ciclo " + s.sistema().ciclo());
        righe.add("parametri " + s.sistema().parametri());
        righe.add("precluse " + s.sistema().calendario().tutte());
        s.sistema().corpoDati().luoghi().forEach(l -> righe.add("luogo " + l.nome() + " " + l.attivo()));
        s.sistema().corpoDati().tipi().forEach(t -> righe.add("tipo " + t.titolo() + " " + t.attivo() + " "
                + t.dati() + " " + t.volontari().stream().map(Volontario::username).sorted().toList()));
        s.sistema().utenti().tutti().forEach(u -> righe.add("utente " + u.ruolo() + " " + u.username() + " "
                + u.attivo() + " " + u.cambioPasswordRichiesto()));
        for (Volontario v : s.sistema().utenti().volontari()) {
            for (YearMonth mese = YearMonth.of(2027, 1); mese.isBefore(YearMonth.of(2027, 5)); mese = mese.plusMonths(1)) {
                righe.add("disponibilita " + v.username() + " " + v.disponibilitaNelMese(mese));
            }
        }
        s.sistema().archivio().tutte().forEach(v -> righe.add("visita " + v.tipo().titolo() + " " + v.data() + " "
                + v.guida().username() + " " + v.stato() + " " + v.iscrizioni().stream()
                .map(i -> i.codice() + ":" + i.fruitore().username() + "×" + i.numeroPersone()).sorted().toList()));
        righe.sort(null);
        return righe;
    }

    @Test
    void loScenarioDimostrativoSopravviveAlRiavvio() {
        Servizi prima = demo();
        assertEquals(new CicloMensile(YearMonth.of(2027, 1), FaseCiclo.RACCOLTA_ISCRIZIONI), prima.sistema().ciclo());
        assertEquals(8, prima.sistema().corpoDati().luoghiAttivi().size());
        assertEquals(12, prima.sistema().corpoDati().tipiAttivi().size());
        assertEquals(8, prima.sistema().utenti().volontariAttivi().size());
        assertFalse(prima.sistema().archivio().tutte().isEmpty());
        assertFalse(prima.sistema().archivio().conStato(StatoVisita.COMPLETA).isEmpty(), "la demo ha una visita completa");
        assertTrue(prima.sistema().archivio().tutte().stream().allMatch(v -> YearMonth.from(v.data()).equals(YearMonth.of(2027, 2))));

        Servizi dopo = avvia(OGGI);
        assertEquals(fotografia(prima), fotografia(dopo));
        assertInstanceOf(Fruitore.class, dopo.accesso().accedi("anna", "anna"));
        assertEquals("admin", dopo.accesso().accedi("admin", "admin").username());
    }

    @Test
    void laChiusuraDelleIscrizioniConfermaOCancellaLeVisiteEAvanzaIlCiclo() {
        Servizi servizi = demo();
        List<Visita> aperte = servizi.sistema().archivio().nelMese(YearMonth.of(2027, 2)).stream()
                .filter(v -> v.stato().aperta()).toList();
        long attese = aperte.stream().filter(v -> v.iscritti() >= v.tipo().dati().minPartecipanti()).count();

        ServizioCiclo.EsitoChiusura esito = servizi.ciclo().chiudiRaccoltaIscrizioni();
        assertEquals(attese, esito.confermate());
        assertEquals(aperte.size() - attese, esito.cancellate());
        assertTrue(aperte.stream().allMatch(v -> v.stato() == StatoVisita.CONFERMATA || v.stato() == StatoVisita.CANCELLATA));
        assertEquals(new CicloMensile(YearMonth.of(2027, 1), FaseCiclo.RACCOLTA_DISPONIBILITA), servizi.sistema().ciclo());
        assertEquals(YearMonth.of(2027, 3), servizi.disponibilita().mese());
        assertThrows(EccezioneDominio.class, servizi.ciclo()::chiudiRaccoltaIscrizioni);

        assertEquals(fotografia(servizi), fotografia(avvia(OGGI)));
    }

    @Test
    void iscrizioneEDisdettaVengonoSalvate() {
        Servizi servizi = demo();
        Fruitore marco = (Fruitore) servizi.accesso().accedi("marco", "marco");
        Visita visita = servizi.iscrizioni().visitePrenotabili(marco).stream()
                .filter(v -> v.postiLiberi() >= 2).findFirst().orElseThrow();
        Iscrizione iscrizione = servizi.iscrizioni().iscrivi(marco, visita, 2);
        assertTrue(iscrizione.codice().matches("VG-[A-Z0-9]{4,}"), iscrizione.codice());

        Servizi riavviato = avvia(OGGI);
        Fruitore marcoDopo = (Fruitore) riavviato.accesso().accedi("marco", "marco");
        Iscrizione salvata = riavviato.sistema().archivio().iscrizione(iscrizione.codice()).orElseThrow();
        assertEquals(2, salvata.numeroPersone());
        assertEquals(marcoDopo, salvata.fruitore());

        riavviato.iscrizioni().disdici(marcoDopo, salvata);
        assertTrue(avvia(OGGI).sistema().archivio().iscrizione(iscrizione.codice()).isEmpty());
    }

    @Test
    void disponibilitaDatePrecluseEParametriVengonoSalvati() {
        Servizi servizi = avvia(OGGI);
        servizi.corpoDati().configura(new ImportatoreXml().datiDimostrativi(), true);
        assertEquals(YearMonth.of(2027, 2), servizi.disponibilita().mese());
        assertEquals(YearMonth.of(2027, 3), servizi.ciclo().meseDatePrecluse());

        Volontario volontario = servizi.sistema().utenti().volontariAttivi().get(0);
        Set<LocalDate> scelti = new TreeSet<>(List.copyOf(servizi.disponibilita().giorniSelezionabili(volontario)).subList(0, 2));
        servizi.disponibilita().impostaDisponibilita(volontario, scelti);
        servizi.ciclo().impostaDatePrecluse(Set.of(LocalDate.of(2027, 3, 1), LocalDate.of(2027, 3, 19)));
        servizi.ciclo().impostaMaxPersone(7);

        Servizi dopo = avvia(OGGI);
        Volontario stesso = (Volontario) dopo.sistema().utenti().trova(volontario.username()).orElseThrow();
        assertEquals(scelti, dopo.disponibilita().disponibilita(stesso));
        assertEquals(Set.of(LocalDate.of(2027, 3, 1), LocalDate.of(2027, 3, 19)), dopo.ciclo().datePrecluse());
        assertEquals(7, dopo.sistema().parametri().maxPersonePerIscrizione());

        dopo.ciclo().impostaDatePrecluse(Set.of(LocalDate.of(2027, 3, 19)));
        assertEquals(Set.of(LocalDate.of(2027, 3, 19)), avvia(OGGI).ciclo().datePrecluse());
        assertEquals("err.date_precluse.fuori_mese", assertThrows(EccezioneDominio.class,
                () -> dopo.ciclo().impostaDatePrecluse(Set.of(LocalDate.of(2027, 4, 1)))).chiave());
    }

    @Test
    void leDisponibilitaSiIndicanoSoloDuranteLaRaccolta() {
        Servizi servizi = demo();
        Volontario volontario = servizi.sistema().utenti().volontariAttivi().get(0);
        assertFalse(servizi.disponibilita().raccoltaAperta());
        assertThrows(EccezioneDominio.class, () -> servizi.disponibilita().impostaDisponibilita(volontario, Set.of()));
    }

    @Test
    void dopoUnLungoPeriodoDiInattivitaIlCicloSiRiallinea() {
        avvia(OGGI).corpoDati().configura(new ImportatoreXml().datiDimostrativi(), true);
        assertFalse(avvia(LocalDate.of(2027, 1, 20)).ciclo().riallineaCiclo(), "un ritardo di qualche giorno non fa saltare mesi");

        LocalDate molto_dopo = LocalDate.of(2027, 2, 3);
        Servizi servizi = avvia(molto_dopo);
        assertTrue(servizi.ciclo().riallineaCiclo());
        assertEquals(CicloMensile.iniziale(molto_dopo), servizi.sistema().ciclo());
        assertEquals(CicloMensile.iniziale(molto_dopo), avvia(molto_dopo).sistema().ciclo());
    }

    @Test
    void laRimozioneACascataDisattivaGliElementiMaConservaLoStorico() {
        Servizi servizi = demo();
        servizi.ciclo().chiudiRaccoltaIscrizioni();
        servizi.ciclo().chiudiRaccoltaDisponibilita();
        servizi.ciclo().generaPiano();
        assertEquals(FaseCiclo.MODIFICA_CORPO_DATI, servizi.sistema().ciclo().fase());
        int visite = servizi.sistema().archivio().dimensione();

        Luogo luogo = servizi.sistema().corpoDati().luoghiAttivi().get(0);
        EffettiRimozione effetti = servizi.corpoDati().effettiRimozione(luogo);
        servizi.corpoDati().rimuovi(effetti);
        assertFalse(luogo.attivo());

        Servizi dopo = avvia(OGGI);
        assertTrue(dopo.sistema().corpoDati().luogoAttivo(luogo.nome()).isEmpty());
        effetti.tipi().forEach(t -> assertTrue(dopo.sistema().corpoDati().tipoAttivo(t.titolo()).isEmpty()));
        effetti.volontari().forEach(v -> assertFalse(dopo.sistema().utenti().trova(v.username()).orElseThrow().attivo()));
        assertEquals(visite, dopo.sistema().archivio().dimensione(), "lo storico delle visite resta consultabile");
        assertEquals(fotografia(servizi), fotografia(dopo));
    }

    @Test
    void accessoRegistrazioneECambioPassword() {
        Servizi servizi = avvia(OGGI);
        assertEquals("err.accesso.credenziali_errate",
                assertThrows(EccezioneDominio.class, () -> servizi.accesso().accedi("admin", "sbagliata")).chiave());
        Fruitore sofia = servizi.accesso().registraFruitore("Sofia", "sofia123");
        assertEquals("sofia", sofia.username(), "gli username sono normalizzati in minuscolo");
        assertThrows(EccezioneDominio.class, () -> servizi.accesso().registraFruitore("SOFIA", "altra123"));
        assertEquals("err.password.uguale",
                assertThrows(EccezioneDominio.class, () -> servizi.accesso().cambiaPassword(sofia, "sofia123")).chiave());
        servizi.accesso().cambiaPassword(sofia, "nuova-password");

        Servizi dopo = avvia(OGGI);
        Utente utente = dopo.accesso().accedi("sofia", "nuova-password");
        assertFalse(utente.cambioPasswordRichiesto());
        assertThrows(EccezioneDominio.class, () -> dopo.accesso().accedi("sofia", "sofia123"));
    }
}
