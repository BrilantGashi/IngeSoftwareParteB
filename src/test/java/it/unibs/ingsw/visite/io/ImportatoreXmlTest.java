package it.unibs.ingsw.visite.io;

import it.unibs.ingsw.visite.model.EccezioneDominio;
import it.unibs.ingsw.visite.model.Periodo;
import it.unibs.ingsw.visite.model.TipoStrada;
import it.unibs.ingsw.visite.service.DatiIniziali;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.MonthDay;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ImportatoreXmlTest {

    private static final String VALIDO = """
            <?xml version="1.0" encoding="UTF-8"?>
            <corpoDati>
                <ambitoTerritoriale provincia="Bergamo">
                    <comune nome="Bergamo" cap="24121"/>
                    <comune nome="Clusone" cap="24023"/>
                </ambitoTerritoriale>
                <maxPersonePerIscrizione>3</maxPersonePerIscrizione>
                <luoghi>
                    <luogo nome="Città Alta">
                        <descrizione>Il borgo antico</descrizione>
                        <indirizzo tipo="Piazza" strada="Vecchia" comune="Bergamo"/>
                        <tipoVisita titolo="Le mura venete">
                            <descrizione>Passeggiata sui bastioni</descrizione>
                            <puntoIncontro>Porta San Giacomo</puntoIncontro>
                            <periodo dal="1/11" al="28/2"/>
                            <giorni>sat, Domenica</giorni>
                            <orario inizio="9.30" durata="120"/>
                            <partecipanti min="3" max="15"/>
                            <biglietto>sì</biglietto>
                            <volontari>
                                <volontario username="pverdi" password="segreta1"/>
                                <volontario username="gneri"/>
                            </volontari>
                        </tipoVisita>
                    </luogo>
                </luoghi>
            </corpoDati>
            """;

    private final ImportatoreXml importatore = new ImportatoreXml();

    private DatiIniziali leggi(String xml) {
        return importatore.leggi(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));
    }

    private EccezioneDominio errore(String xml) {
        return assertThrows(EccezioneDominio.class, () -> leggi(xml));
    }

    @Test
    void leggeTuttiICampi() {
        DatiIniziali dati = leggi(VALIDO);
        assertEquals("Bergamo", dati.provincia());
        assertEquals(List.of(new DatiIniziali.Comune("Bergamo", "24121"), new DatiIniziali.Comune("Clusone", "24023")),
                dati.comuni());
        assertEquals(3, dati.maxPersonePerIscrizione());

        DatiIniziali.Luogo luogo = dati.luoghi().get(0);
        assertEquals("Città Alta", luogo.nome());
        assertEquals(TipoStrada.PIAZZA, luogo.tipoStrada());
        assertEquals("Vecchia", luogo.nomeStrada());
        assertEquals("", luogo.civico());
        assertEquals("Bergamo", luogo.comune());

        DatiIniziali.TipoVisita tipo = luogo.tipi().get(0);
        assertEquals("Le mura venete", tipo.dati().titolo());
        assertEquals(new Periodo(MonthDay.of(11, 1), MonthDay.of(2, 28)), tipo.dati().periodo());
        assertEquals(EnumSet.of(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY), tipo.dati().giorni());
        assertEquals(LocalTime.of(9, 30), tipo.dati().oraInizio());
        assertEquals(120, tipo.dati().durataMinuti());
        assertTrue(tipo.dati().bigliettoNecessario());
        assertEquals(3, tipo.dati().minPartecipanti());
        assertEquals(15, tipo.dati().maxPartecipanti());
        assertEquals(List.of(new DatiIniziali.Volontario("pverdi", "segreta1"), new DatiIniziali.Volontario("gneri", null)),
                tipo.volontari());
        assertNull(tipo.volontari().get(1).passwordIniziale());
    }

    @Test
    void leggeIDatiDimostrativiInclusi() {
        DatiIniziali dati = importatore.datiDimostrativi();
        assertEquals("Brescia", dati.provincia());
        assertEquals(8, dati.luoghi().size());
        assertEquals(12, dati.numeroTipi());
        assertEquals(8, dati.numeroVolontari());
    }

    @Test
    void leggeDaFileERiportaIFileMancanti(@TempDir Path cartella) throws IOException {
        Path file = Files.writeString(cartella.resolve("corpo dati.xml"), VALIDO);
        assertEquals("Bergamo", importatore.leggi(file).provincia());
        assertEquals("err.import.file_non_trovato",
                assertThrows(EccezioneDominio.class, () -> importatore.leggi(cartella.resolve("manca.xml"))).chiave());
        assertEquals("err.import.file_non_trovato",
                assertThrows(EccezioneDominio.class, () -> importatore.leggi(cartella)).chiave());
    }

    @Test
    void segnalaGliErroriIndicandoDove() {
        assertEquals("err.import.radice", errore("<dati/>").chiave());
        assertEquals("err.import.xml_riga", errore("<corpoDati>").chiave());
        assertEquals("err.import.elemento_mancante",
                errore(VALIDO.replace("<maxPersonePerIscrizione>3</maxPersonePerIscrizione>", "")).chiave());
        assertEquals("err.import.attributo_mancante", errore(VALIDO.replace(" provincia=\"Bergamo\"", "")).chiave());
        assertEquals("err.import.valore", errore(VALIDO.replace("9.30", "nove")).chiave());
        assertEquals("err.import.valore", errore(VALIDO.replace("<biglietto>sì</biglietto>", "<biglietto>forse</biglietto>")).chiave());
        assertEquals("err.import.valore", errore(VALIDO.replace("tipo=\"Piazza\"", "tipo=\"Galleria\"")).chiave());

        EccezioneDominio nelTipo = errore(VALIDO.replace("durata=\"120\"", "durata=\"0\""));
        assertEquals("err.import.nel_tipo", nelTipo.chiave());
        assertTrue(Arrays.asList(nelTipo.argomenti()).contains("Le mura venete"));
        assertEquals("err.import.nel_tipo", errore(VALIDO.replace("sat, Domenica", "sat, festivi")).chiave());
    }

    @Test
    void rifiutaDoctypeEdEntitaEsterne(@TempDir Path cartella) throws IOException {
        Path segreto = Files.writeString(cartella.resolve("segreto.txt"), "riservato");
        String xxe = "<?xml version=\"1.0\"?>\n<!DOCTYPE corpoDati [<!ENTITY x SYSTEM \"" + segreto.toUri() + "\">]>\n"
                + "<corpoDati>&x;</corpoDati>";
        EccezioneDominio e = errore(xxe);
        assertEquals("err.import.xml_riga", e.chiave());
        assertFalse(Arrays.toString(e.argomenti()).contains("riservato"));
    }

    @Test
    void riconosceIGiorniInItalianoEInInglese() {
        assertEquals(EnumSet.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY), GiorniSettimana.analizza("Lunedì mercoledi"));
        assertEquals(EnumSet.of(DayOfWeek.FRIDAY, DayOfWeek.SUNDAY), GiorniSettimana.analizza("fri;SUN"));
        assertEquals(EnumSet.allOf(DayOfWeek.class), GiorniSettimana.analizza("tutti"));
        assertEquals(Set.of(DayOfWeek.SATURDAY), GiorniSettimana.analizza(" sab , sabato "));
        assertEquals("err.import.giorno_sconosciuto",
                assertThrows(EccezioneDominio.class, () -> GiorniSettimana.analizza("lun festivi")).chiave());
        assertEquals("err.tipo.giorni_vuoti", assertThrows(EccezioneDominio.class, () -> GiorniSettimana.analizza(" , ")).chiave());
    }
}
