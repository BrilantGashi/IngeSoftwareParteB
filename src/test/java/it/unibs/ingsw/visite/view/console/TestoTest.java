package it.unibs.ingsw.visite.view.console;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TestoTest {

    @Test
    void vaACapoTraLeParoleESpezzaSoloLeParoleTroppoLunghe() {
        assertEquals(List.of("Il Castello", "di Brescia"), Testo.aCapo("Il Castello di Brescia", 11));
        assertEquals(List.of("abcd", "efgh", "ij"), Testo.aCapo("abcdefghij", 4));
        assertEquals(List.of("a", "bcd", "e"), Testo.aCapo("a bcd e", 3));
        assertEquals(List.of(""), Testo.aCapo("   ", 10));
        assertEquals(List.of("x"), Testo.aCapo("x", 0));
    }

    @Test
    void gliSpaziIndivisibiliTengonoUniteLeParole() {
        String testo = "Corpo dati: " + Testo.indivisibile("8 volontari");
        assertEquals(List.of("Corpo dati:", Testo.indivisibile("8 volontari")), Testo.aCapo(testo, 15));
    }

    @Test
    void laLarghezzaIgnoraLeSequenzeDiStile() {
        Stile stile = new Stile(true);
        String colorato = stile.grassetto("ciao") + " " + stile.attenuato("mondo");
        assertEquals(10, Testo.larghezza(colorato));
        assertEquals("ciao mondo", Testo.senzaStile(colorato));
        assertEquals(3, Testo.larghezza("più"));
    }

    @Test
    void adattaETroncaAllaLarghezzaRichiesta() {
        assertEquals("ab   ", Testo.adatta("ab", 5, Allineamento.SINISTRA, "…"));
        assertEquals("   ab", Testo.adatta("ab", 5, Allineamento.DESTRA, "…"));
        assertEquals(" ab  ", Testo.adatta("ab", 5, Allineamento.CENTRO, "…"));
        assertEquals("Mus…", Testo.adatta("Museo di Santa Giulia", 4, Allineamento.SINISTRA, "…"));
        assertEquals("Mu...", Testo.tronca("Museo di", 5, "..."));
        assertEquals("Museo", Testo.tronca("Museo", 5, "..."));
    }

    @Test
    void traslitteraMantenendoUnCarattereAlPostoDiUno() {
        String originale = "Città «bella» – più · è ☃";
        String ascii = Testo.traslittera(originale, StandardCharsets.US_ASCII.newEncoder());
        assertEquals("Citta \"bella\" - piu - e ?", ascii);
        assertEquals(originale.length(), ascii.length());
        assertEquals(originale, Testo.traslittera(originale, StandardCharsets.UTF_8.newEncoder()));
    }

    @Test
    void maiuscolaIniziale() {
        assertEquals("Martedì 12 gennaio", Testo.maiuscolaIniziale("martedì 12 gennaio"));
        assertEquals("", Testo.maiuscolaIniziale(""));
    }
}
