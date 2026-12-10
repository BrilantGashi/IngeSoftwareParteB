package it.unibs.ingsw.visite.model;

import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.MonthDay;
import java.util.Set;

import static it.unibs.ingsw.visite.model.Fixture.dati;
import static java.time.DayOfWeek.MONDAY;
import static java.time.DayOfWeek.SATURDAY;
import static java.time.DayOfWeek.SUNDAY;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DatiTipoVisitaTest {

    private static final Periodo TUTTO = Periodo.TUTTO_L_ANNO;

    private static String chiaveErrore(Runnable azione) {
        return assertThrows(EccezioneDominio.class, azione::run).chiave();
    }

    @Test
    void calcolaLOraDiFine() {
        DatiTipoVisita d = dati("Castello", TUTTO, LocalTime.of(10, 30), 90, 2, 10, SATURDAY);
        assertEquals(LocalTime.of(12, 0), d.oraFine());
    }

    @Test
    void rifiutaDatiNonValidi() {
        assertEquals("err.tipo.giorni_vuoti", chiaveErrore(() -> new DatiTipoVisita("T", "D", "P", TUTTO, Set.of(),
                LocalTime.NOON, 60, false, 1, 5)));
        assertEquals("err.tipo.oltre_mezzanotte",
                chiaveErrore(() -> dati("T", TUTTO, LocalTime.of(23, 0), 60, 1, 5, MONDAY)));
        assertEquals("err.tipo.durata_non_valida",
                chiaveErrore(() -> dati("T", TUTTO, LocalTime.NOON, 0, 1, 5, MONDAY)));
        assertEquals("err.tipo.min_non_valido",
                chiaveErrore(() -> dati("T", TUTTO, LocalTime.NOON, 60, 0, 5, MONDAY)));
        assertEquals("err.tipo.max_minore_min",
                chiaveErrore(() -> dati("T", TUTTO, LocalTime.NOON, 60, 6, 5, MONDAY)));
        assertEquals("err.tipo.max_eccessivo",
                chiaveErrore(() -> dati("T", TUTTO, LocalTime.NOON, 60, 1, DatiTipoVisita.MAX_PARTECIPANTI + 1, MONDAY)));
    }

    @Test
    void unaVisitaPuoIniziareQuandoLAltraFinisce() {
        DatiTipoVisita mattina = dati("A", TUTTO, LocalTime.of(10, 0), 60, 1, 5, SATURDAY);
        DatiTipoVisita dopo = dati("B", TUTTO, LocalTime.of(11, 0), 60, 1, 5, SATURDAY);
        DatiTipoVisita accavallata = dati("C", TUTTO, LocalTime.of(10, 30), 60, 1, 5, SATURDAY);
        assertFalse(mattina.orarioSiSovrapponeA(dopo));
        assertTrue(mattina.orarioSiSovrapponeA(accavallata));
        assertTrue(accavallata.orarioSiSovrapponeA(dopo));
    }

    @Test
    void sovrapposizionePotenzialeRichiedeGiorniEPeriodiInComune() {
        Periodo estate = new Periodo(MonthDay.of(6, 1), MonthDay.of(8, 31));
        Periodo inverno = new Periodo(MonthDay.of(12, 1), MonthDay.of(2, 28));
        DatiTipoVisita a = dati("A", estate, LocalTime.of(10, 0), 60, 1, 5, SATURDAY);
        assertTrue(a.potenzialmenteSovrappostaA(dati("B", TUTTO, LocalTime.of(10, 30), 60, 1, 5, SATURDAY, SUNDAY)));
        assertFalse(a.potenzialmenteSovrappostaA(dati("C", TUTTO, LocalTime.of(10, 30), 60, 1, 5, SUNDAY)));
        assertFalse(a.potenzialmenteSovrappostaA(dati("D", inverno, LocalTime.of(10, 30), 60, 1, 5, SATURDAY)));
    }

    @Test
    void iGiorniSonoUnaCopiaImmodificabile() {
        DatiTipoVisita d = dati("A", TUTTO, LocalTime.NOON, 60, 1, 5, DayOfWeek.FRIDAY);
        assertThrows(UnsupportedOperationException.class, () -> d.giorni().add(MONDAY));
    }
}
