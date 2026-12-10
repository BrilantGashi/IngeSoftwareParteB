package it.unibs.ingsw.visite.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;

import static java.time.DayOfWeek.SATURDAY;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VisitaTest {

    private static final LocalDate OGGI = LocalDate.of(2027, 1, 10);
    private static final LocalDate GIORNO = LocalDate.of(2027, 2, 6);
    private static final int MAX_PER_ISCRIZIONE = 4;

    private Visita visita;
    private int codici;

    @BeforeEach
    void prepara() {
        // da 2 a 10 partecipanti
        TipoVisita tipo = Fixture.tipo(Fixture.luogo("Castello"), "Il Castello", LocalTime.of(10, 0), 60, SATURDAY);
        visita = new Visita(Fixture.id(), tipo, GIORNO, Fixture.volontario("guida"), StatoVisita.PROPOSTA);
    }

    private Iscrizione iscrivi(String fruitore, int persone) {
        Iscrizione i = visita.nuovaIscrizione("VG-" + (++codici), Fixture.fruitore(fruitore), persone, MAX_PER_ISCRIZIONE, OGGI);
        visita.registra(i);
        return i;
    }

    private String errore(Runnable azione) {
        return assertThrows(EccezioneDominio.class, azione::run).chiave();
    }

    @Test
    void diventaCompletaQuandoFinisconoIPostiETornaPropostaConUnaDisdetta() {
        iscrivi("anna", 4);
        iscrivi("luca", 4);
        assertEquals(StatoVisita.PROPOSTA, visita.stato());
        Iscrizione ultima = iscrivi("giulia", 2);
        assertEquals(StatoVisita.COMPLETA, visita.stato());
        assertEquals(0, visita.postiLiberi());
        assertFalse(visita.prenotabile(OGGI));

        visita.verificaDisdetta(ultima, OGGI);
        visita.rimuovi(ultima);
        assertEquals(StatoVisita.PROPOSTA, visita.stato());
        assertEquals(2, visita.postiLiberi());
    }

    @Test
    void regoleDiIscrizione() {
        Fruitore anna = Fixture.fruitore("anna");
        visita.registra(visita.nuovaIscrizione("VG-A", anna, 2, MAX_PER_ISCRIZIONE, OGGI));
        assertEquals("err.iscrizione.gia_iscritto",
                errore(() -> visita.nuovaIscrizione("VG-B", anna, 1, MAX_PER_ISCRIZIONE, OGGI)));
        assertEquals("err.iscrizione.persone_fuori_limite",
                errore(() -> visita.nuovaIscrizione("VG-C", Fixture.fruitore("luca"), 5, MAX_PER_ISCRIZIONE, OGGI)));
        assertEquals("err.iscrizione.persone_fuori_limite",
                errore(() -> visita.nuovaIscrizione("VG-C", Fixture.fruitore("luca"), 0, MAX_PER_ISCRIZIONE, OGGI)));
        assertEquals("err.iscrizione.troppo_tardi",
                errore(() -> visita.nuovaIscrizione("VG-D", Fixture.fruitore("marco"), 1, MAX_PER_ISCRIZIONE, GIORNO)));
        iscrivi("luca", 4);
        iscrivi("giulia", 3); // 9 posti su 10
        assertEquals("err.iscrizione.posti_insufficienti",
                errore(() -> visita.nuovaIscrizione("VG-E", Fixture.fruitore("marco"), 2, MAX_PER_ISCRIZIONE, OGGI)));
    }

    @Test
    void nonCiSiIscriveAUnaVisitaCompleta() {
        iscrivi("anna", 4);
        iscrivi("luca", 4);
        iscrivi("giulia", 2);
        assertEquals("err.iscrizione.visita_completa",
                errore(() -> visita.nuovaIscrizione("VG-X", Fixture.fruitore("marco"), 1, MAX_PER_ISCRIZIONE, OGGI)));
    }

    @Test
    void allaChiusuraEConfermataSoloSeRaggiungeIlMinimo() {
        assertEquals(StatoVisita.CANCELLATA, visita.statoAllaChiusura());
        iscrivi("anna", 1);
        assertEquals(StatoVisita.CANCELLATA, visita.statoAllaChiusura());
        iscrivi("luca", 1);
        assertEquals(StatoVisita.CONFERMATA, visita.statoAllaChiusura());
    }

    @Test
    void conIlPassareDeiGiorniUnaVisitaConfermataDiventaEffettuata() {
        iscrivi("anna", 3);
        assertEquals(StatoVisita.PROPOSTA, visita.statoAl(GIORNO.minusDays(1)));
        assertEquals(StatoVisita.CONFERMATA, visita.statoAl(GIORNO), "il giorno stesso le iscrizioni sono chiuse");
        assertEquals(StatoVisita.EFFETTUATA, visita.statoAl(GIORNO.plusDays(1)));
    }

    @Test
    void laDisdettaNonEConsentitaIlGiornoDellaVisitaNeDopoLaChiusura() {
        Iscrizione i = iscrivi("anna", 2);
        assertEquals("err.disdetta.troppo_tardi", errore(() -> visita.verificaDisdetta(i, GIORNO)));
        visita.cambiaStato(StatoVisita.CONFERMATA);
        assertEquals("err.disdetta.non_consentita", errore(() -> visita.verificaDisdetta(i, OGGI)));
    }

    @Test
    void transizioniDiStatoAmmesse() {
        assertTrue(StatoVisita.PROPOSTA.puoEvolvereIn(StatoVisita.EFFETTUATA));
        assertTrue(StatoVisita.COMPLETA.puoEvolvereIn(StatoVisita.PROPOSTA));
        assertFalse(StatoVisita.CANCELLATA.puoEvolvereIn(StatoVisita.PROPOSTA));
        assertFalse(StatoVisita.EFFETTUATA.puoEvolvereIn(StatoVisita.CONFERMATA));
        visita.cambiaStato(StatoVisita.CANCELLATA);
        assertThrows(IllegalStateException.class, () -> visita.cambiaStato(StatoVisita.CONFERMATA));
    }
}
