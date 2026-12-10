package it.unibs.ingsw.visite.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.YearMonth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CicloMensileTest {

    @Test
    void ilMeseDiRiferimentoCambiaIlGiorno16() {
        assertEquals(YearMonth.of(2026, 12), CicloMensile.meseRiferimentoPer(LocalDate.of(2026, 12, 15)));
        assertEquals(YearMonth.of(2027, 1), CicloMensile.meseRiferimentoPer(LocalDate.of(2026, 12, 16)));
    }

    @Test
    void mesiDelCicloRispettoAlRiferimento() {
        CicloMensile ciclo = new CicloMensile(YearMonth.of(2026, 11), FaseCiclo.RACCOLTA_DISPONIBILITA);
        assertEquals(YearMonth.of(2026, 12), ciclo.mesePiano());
        assertEquals(YearMonth.of(2027, 1), ciclo.meseDisponibilita());
        assertEquals(YearMonth.of(2027, 2), ciclo.meseDatePrecluse());
    }

    @Test
    void unGiroCompletoAvanzaDiUnMese() {
        CicloMensile ciclo = CicloMensile.iniziale(LocalDate.of(2026, 12, 10));
        assertEquals(FaseCiclo.RACCOLTA_DISPONIBILITA, ciclo.fase());
        assertEquals(YearMonth.of(2026, 12), ciclo.meseRiferimento());

        ciclo = ciclo.avanza();
        assertEquals(FaseCiclo.GENERAZIONE_PIANO, ciclo.fase());
        assertEquals(YearMonth.of(2027, 1), ciclo.meseRiferimento(), "chiudere la raccolta fa avanzare il mese");
        assertEquals(YearMonth.of(2027, 2), ciclo.mesePiano(), "il piano riguarda le disponibilità appena raccolte");

        ciclo = ciclo.avanza().avanza();
        assertEquals(FaseCiclo.RACCOLTA_ISCRIZIONI, ciclo.fase());
        ciclo = ciclo.avanza();
        assertEquals(FaseCiclo.RACCOLTA_DISPONIBILITA, ciclo.fase());
        assertEquals(YearMonth.of(2027, 1), ciclo.meseRiferimento());
        assertEquals(YearMonth.of(2027, 3), ciclo.meseDisponibilita());
    }

    @Test
    void richiedereUnaFaseDiversaELancia() {
        CicloMensile ciclo = CicloMensile.iniziale(LocalDate.of(2026, 12, 10));
        EccezioneDominio e = assertThrows(EccezioneDominio.class, () -> ciclo.richiediFase(FaseCiclo.GENERAZIONE_PIANO));
        assertEquals("err.ciclo.fase_errata", e.chiave());
    }
}
