package it.unibs.ingsw.visite.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.MonthDay;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PeriodoTest {

    private static Periodo periodo(int meseDal, int giornoDal, int meseAl, int giornoAl) {
        return new Periodo(MonthDay.of(meseDal, giornoDal), MonthDay.of(meseAl, giornoAl));
    }

    @Test
    void periodoNellAnnoContieneGliEstremi() {
        Periodo estate = periodo(6, 1, 8, 31);
        assertFalse(estate.scavallaAnno());
        assertTrue(estate.contiene(LocalDate.of(2027, 6, 1)));
        assertTrue(estate.contiene(LocalDate.of(2027, 8, 31)));
        assertFalse(estate.contiene(LocalDate.of(2027, 5, 31)));
        assertFalse(estate.contiene(LocalDate.of(2027, 9, 1)));
    }

    @Test
    void periodoCheScavallaLAnno() {
        Periodo inverno = periodo(11, 1, 2, 28);
        assertTrue(inverno.scavallaAnno());
        assertTrue(inverno.contiene(LocalDate.of(2026, 12, 25)));
        assertTrue(inverno.contiene(LocalDate.of(2027, 1, 10)));
        assertFalse(inverno.contiene(LocalDate.of(2027, 3, 1)));
        assertFalse(inverno.contiene(LocalDate.of(2027, 10, 31)));
    }

    @Test
    void tuttoLAnnoContieneAncheIl29Febbraio() {
        assertTrue(Periodo.TUTTO_L_ANNO.contiene(LocalDate.of(2028, 2, 29)));
    }

    @Test
    void intersezioneTraPeriodi() {
        assertTrue(periodo(3, 1, 6, 30).siInterseca(periodo(6, 30, 9, 1)));
        assertFalse(periodo(3, 1, 6, 29).siInterseca(periodo(6, 30, 9, 1)));
        assertTrue(periodo(11, 1, 2, 28).siInterseca(periodo(1, 15, 1, 20)));
        assertFalse(periodo(11, 1, 2, 28).siInterseca(periodo(4, 1, 9, 30)));
    }
}
