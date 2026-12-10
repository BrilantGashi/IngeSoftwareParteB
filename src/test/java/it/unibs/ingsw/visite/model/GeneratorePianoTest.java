package it.unibs.ingsw.visite.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.MonthDay;
import java.time.YearMonth;
import java.util.List;

import static java.time.DayOfWeek.SATURDAY;
import static java.time.DayOfWeek.SUNDAY;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GeneratorePianoTest {

    private static final YearMonth FEBBRAIO = YearMonth.of(2027, 2);
    private static final LocalDate OGGI = LocalDate.of(2026, 12, 20);
    private static final LocalDate SABATO_6 = LocalDate.of(2027, 2, 6);
    private static final LocalDate DOMENICA_7 = LocalDate.of(2027, 2, 7);

    private Sistema sistema;
    private Luogo castello;
    private Volontario mario;
    private Volontario lucia;

    @BeforeEach
    void prepara() {
        sistema = Fixture.sistema(new CicloMensile(YearMonth.of(2027, 1), FaseCiclo.GENERAZIONE_PIANO));
        castello = Fixture.luogo("Castello");
        sistema.corpoDati().aggiungiLuogo(castello);
        mario = Fixture.volontario("mario");
        lucia = Fixture.volontario("lucia");
        sistema.utenti().aggiungi(mario);
        sistema.utenti().aggiungi(lucia);
    }

    private TipoVisita tipo(String titolo, LocalTime inizio, Periodo periodo, Volontario... volontari) {
        TipoVisita tipo = new TipoVisita(Fixture.id(), castello,
                Fixture.dati(titolo, periodo, inizio, 60, 1, 10, SATURDAY, SUNDAY), true);
        for (Volontario v : volontari) {
            tipo.associaVolontario(v);
        }
        sistema.corpoDati().aggiungiTipo(tipo);
        return tipo;
    }

    private List<Visita> genera() {
        return new GeneratorePiano().genera(sistema, FEBBRAIO, OGGI);
    }

    @Test
    void senzaDisponibilitaIlPianoEVuoto() {
        tipo("Mattina", LocalTime.of(10, 0), Periodo.TUTTO_L_ANNO, mario);
        assertTrue(genera().isEmpty());
    }

    @Test
    void unaVisitaPerOgniGiornoAmmessoInCuiUnVolontarioEDisponibile() {
        tipo("Mattina", LocalTime.of(10, 0), Periodo.TUTTO_L_ANNO, mario);
        mario.aggiungiDisponibilita(SABATO_6);
        mario.aggiungiDisponibilita(DOMENICA_7);
        mario.aggiungiDisponibilita(LocalDate.of(2027, 2, 8)); // lunedì: il tipo non si svolge
        List<Visita> piano = genera();
        assertEquals(List.of(SABATO_6, DOMENICA_7), piano.stream().map(Visita::data).toList());
        assertTrue(piano.stream().allMatch(v -> v.guida() == mario && v.stato() == StatoVisita.PROPOSTA));
    }

    @Test
    void rispettaDatePrecluseEPeriodoDelTipo() {
        tipo("Solo da marzo", LocalTime.of(15, 0), new Periodo(MonthDay.of(3, 1), MonthDay.of(10, 31)), mario);
        tipo("Mattina", LocalTime.of(10, 0), Periodo.TUTTO_L_ANNO, mario);
        mario.aggiungiDisponibilita(SABATO_6);
        mario.aggiungiDisponibilita(DOMENICA_7);
        sistema.calendario().aggiungi(DOMENICA_7);
        List<Visita> piano = genera();
        assertEquals(1, piano.size());
        assertEquals("Mattina", piano.get(0).tipo().titolo());
        assertEquals(SABATO_6, piano.get(0).data());
    }

    @Test
    void unVolontarioGuidaAlPiuUnaVisitaAlGiornoEIlCaricoVieneDistribuito() {
        tipo("Mattina", LocalTime.of(10, 0), Periodo.TUTTO_L_ANNO, mario, lucia);
        tipo("Pomeriggio", LocalTime.of(15, 0), Periodo.TUTTO_L_ANNO, mario, lucia);
        for (Volontario v : List.of(mario, lucia)) {
            v.aggiungiDisponibilita(SABATO_6);
            v.aggiungiDisponibilita(DOMENICA_7);
        }
        List<Visita> piano = genera();
        assertEquals(4, piano.size());
        for (LocalDate giorno : List.of(SABATO_6, DOMENICA_7)) {
            List<Volontario> guide = piano.stream().filter(v -> v.data().equals(giorno)).map(Visita::guida).toList();
            assertEquals(2, guide.size());
            assertTrue(guide.contains(mario) && guide.contains(lucia), "le due visite del giorno hanno guide diverse");
        }
    }

    @Test
    void nessunaVisitaNeiGiorniGiaPassati() {
        tipo("Mattina", LocalTime.of(10, 0), Periodo.TUTTO_L_ANNO, mario);
        mario.aggiungiDisponibilita(SABATO_6);
        mario.aggiungiDisponibilita(DOMENICA_7);
        List<Visita> piano = new GeneratorePiano().genera(sistema, FEBBRAIO, SABATO_6);
        assertEquals(List.of(DOMENICA_7), piano.stream().map(Visita::data).toList());
    }
}
