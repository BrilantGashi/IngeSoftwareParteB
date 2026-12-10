package it.unibs.ingsw.visite.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Set;

import static java.time.DayOfWeek.FRIDAY;
import static java.time.DayOfWeek.SATURDAY;
import static java.time.DayOfWeek.SUNDAY;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CorpoDatiTest {

    private CorpoDati corpo;
    private Luogo castello;
    private Luogo museo;
    private TipoVisita sera;
    private TipoVisita mura;
    private TipoVisita vittoria;
    private Volontario fabio;
    private Volontario sara;
    private Volontario gino;

    @BeforeEach
    void prepara() {
        Sistema sistema = Fixture.sistema(new CicloMensile(YearMonth.of(2027, 1), FaseCiclo.MODIFICA_CORPO_DATI));
        corpo = sistema.corpoDati();
        castello = Fixture.luogo("Castello");
        museo = Fixture.luogo("Museo");
        corpo.aggiungiLuogo(castello);
        corpo.aggiungiLuogo(museo);
        fabio = Fixture.volontario("fabio");
        sara = Fixture.volontario("sara");
        gino = Fixture.volontario("gino");
        sera = Fixture.tipo(castello, "Il Castello di sera", LocalTime.of(20, 0), 90, FRIDAY);
        mura = Fixture.tipo(castello, "Le mura", LocalTime.of(10, 0), 120, SUNDAY);
        vittoria = Fixture.tipo(museo, "La Vittoria Alata", LocalTime.of(17, 0), 60, FRIDAY);
        sera.associaVolontario(fabio);
        mura.associaVolontario(fabio);
        mura.associaVolontario(sara);
        vittoria.associaVolontario(gino);
        List.of(sera, mura, vittoria).forEach(corpo::aggiungiTipo);
    }

    private List<Volontario> volontari() {
        return List.of(fabio, sara, gino);
    }

    @Test
    void rimuovereUnVolontarioRimuoveITipiRimastiSenzaGuideEPoiILuoghiVuoti() {
        EffettiRimozione effetti = corpo.effettiRimozione(gino, volontari());
        assertEquals(Set.of(gino), effetti.volontari());
        assertEquals(Set.of(vittoria), effetti.tipi());
        assertEquals(Set.of(museo), effetti.luoghi());
    }

    @Test
    void rimuovereUnTipoRimuoveIVolontariCheNonGuidanoAltro() {
        EffettiRimozione effetti = corpo.effettiRimozione(mura, volontari());
        assertEquals(Set.of(mura), effetti.tipi());
        assertEquals(Set.of(sara), effetti.volontari(), "fabio guida ancora il castello di sera");
        assertEquals(Set.of(), effetti.luoghi());
    }

    @Test
    void rimuovereUnLuogoSiPropagaATuttoCioCheNeDipende() {
        EffettiRimozione effetti = corpo.effettiRimozione(castello, volontari());
        assertEquals(Set.of(castello), effetti.luoghi());
        assertEquals(Set.of(sera, mura), effetti.tipi());
        assertEquals(Set.of(fabio, sara), effetti.volontari());
    }

    @Test
    void nuovoTipoInConflittoDiOrarioNelloStessoLuogo() {
        TipoVisita sovrapposto = Fixture.tipo(castello, "Aperitivo al castello", LocalTime.of(21, 0), 60, FRIDAY, SATURDAY);
        EccezioneDominio e = assertThrows(EccezioneDominio.class, () -> corpo.verificaNuovoTipo(sovrapposto, List.of()));
        assertEquals("err.tipo.conflitto_orario", e.chiave());
        // stesso orario ma in un altro luogo: ammesso
        corpo.verificaNuovoTipo(Fixture.tipo(museo, "Museo di sera", LocalTime.of(20, 0), 60, FRIDAY), List.of());
    }

    @Test
    void titoliENomiUniciSenzaBadareAMaiuscoleESpazi() {
        TipoVisita doppione = Fixture.tipo(museo, "  la vittoria   alata ", LocalTime.of(9, 0), 30, SATURDAY);
        assertEquals("err.tipo.titolo_duplicato",
                assertThrows(EccezioneDominio.class, () -> corpo.verificaNuovoTipo(doppione, List.of())).chiave());
        assertEquals("err.luogo.nome_duplicato",
                assertThrows(EccezioneDominio.class, () -> corpo.verificaNuovoLuogo(Fixture.luogo("CASTELLO"), List.of())).chiave());
    }
}
