package it.unibs.ingsw.visite.view.console;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TabellaTest {

    private static final Stile SENZA_COLORI = new Stile(false);

    private static List<String> rendi(Tabella tabella, int larghezza) {
        List<String> righe = tabella.rendi(Simboli.ASCII, SENZA_COLORI, larghezza);
        for (String riga : righe) {
            assertTrue(Testo.larghezza(riga) <= larghezza, () -> "«" + riga + "» supera " + larghezza + " caratteri");
        }
        return righe;
    }

    private static Tabella agenda() {
        return new Tabella().colonna("Orario").colonnaTesto("Visita").colonnaNumerica("Iscritti")
                .gruppo("Sabato 6 febbraio 2027")
                .riga("10:00", "Santa Giulia: monastero e domus dell'Ortaglia", "3/12")
                .riga("15:00", "Il Capitolium", "0/20")
                .gruppo("Domenica 7 febbraio 2027")
                .riga("10:00", "Il Castello di Brescia e le sue mura venete", "12/12");
    }

    @Test
    void grigliaConBordiEColonneNumericheAllineateADestra() {
        Tabella tabella = new Tabella().colonna("Nome").colonnaNumerica("Posti").riga("Castello", "8").riga("Museo", "12");
        assertEquals(List.of(
                "+----------+-------+",
                "| Nome     | Posti |",
                "+----------+-------+",
                "| Castello |     8 |",
                "| Museo    |    12 |",
                "+----------+-------+"), rendi(tabella, 80));
        assertFalse(tabella.vuota());
        assertEquals(2, tabella.numeroRighe());
    }

    @Test
    void iGruppiOccupanoTuttaLaLarghezzaENonContanoComeRighe() {
        Tabella tabella = agenda();
        List<String> righe = rendi(tabella, 80);
        assertTrue(righe.contains("| Sabato 6 febbraio 2027                                            |"), String.join("\n", righe));
        assertEquals(3, tabella.numeroRighe());
        assertTrue(new Tabella().colonna("x").gruppo("solo un gruppo").vuota());
    }

    @Test
    void seNonCiStaIlTestoVaACapoSoloNelleColonneDiTesto() {
        List<String> righe = rendi(agenda(), 40);
        assertTrue(righe.contains("| 10:00  | Santa Giulia:    |     3/12 |"), String.join("\n", righe));
        assertTrue(righe.contains("|        | dell'Ortaglia    |          |"), String.join("\n", righe));
        assertTrue(righe.stream().anyMatch(r -> r.contains("| 15:00  | Il Capitolium ")));
    }

    @Test
    void senzaSpazioSufficienteLaTabellaDiventaUnElencoDiSchede() {
        Tabella tabella = new Tabella().colonna("Username").colonna("Ruolo").colonna("Stato").colonna("Ultimo accesso")
                .riga("mrossi", "Volontario", "Attivo", "martedì 12 gennaio 2027")
                .riga("anna", "Fruitore", "Attivo", "mai");
        List<String> righe = rendi(tabella, 30);
        assertTrue(righe.stream().anyMatch(r -> r.matches("\\| Username +mrossi +\\|")), String.join("\n", righe));
        assertTrue(righe.stream().anyMatch(r -> r.matches("\\| Ruolo +Fruitore +\\|")), String.join("\n", righe));
        // la stessa tabella, con spazio sufficiente, resta una griglia
        assertTrue(rendi(tabella, 80).get(1).startsWith("| Username | Ruolo "));
    }

    @Test
    void reggeAncheLarghezzeEstreme() {
        for (int larghezza = 12; larghezza <= 120; larghezza += 7) {
            rendi(agenda(), larghezza);
        }
    }
}
