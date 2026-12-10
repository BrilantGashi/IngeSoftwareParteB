package it.unibs.ingsw.visite.i18n;

import it.unibs.ingsw.visite.model.EccezioneDominio;
import it.unibs.ingsw.visite.model.FaseCiclo;
import it.unibs.ingsw.visite.model.Periodo;
import it.unibs.ingsw.visite.model.Ruolo;
import it.unibs.ingsw.visite.model.StatoVisita;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.MonthDay;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MessaggiTest {

    private static final Pattern SEGNAPOSTO = Pattern.compile("\\{(\\d+)}");
    private static final Pattern LETTERALE = Pattern.compile("\"([a-z][a-z0-9_]*(?:\\.[a-z0-9_]+)+)\"");
    private static final Pattern PREFISSO = Pattern.compile("\"([a-z][a-z0-9_]*(?:\\.[a-z0-9_]+)*\\.)\"");

    /** Stringhe del codice che hanno la forma di una chiave ma non lo sono (proprietà di sistema, file, colonne). */
    private static final Set<String> NON_CHIAVI = Set.of(
            "app.lang", "application.properties", "db.password", "db.url", "db.user",
            "native.encoding", "os.name", "stdin.encoding", "stdout.encoding", "sun.stdout.encoding", "user.home",
            "ciclo.fase", "ciclo.mese_riferimento", "parametri.max_persone_iscrizione", "schema.versione",
            "versione.properties");

    @Test
    void leDueLingueHannoLeStesseChiaviEGliStessiSegnaposto() {
        Set<String> it = Messaggi.chiavi(Lingua.ITALIANO);
        Set<String> en = Messaggi.chiavi(Lingua.INGLESE);
        assertEquals(it, en);
        Messaggi italiano = new Messaggi(Lingua.ITALIANO);
        Messaggi inglese = new Messaggi(Lingua.INGLESE);
        List<String> diversi = new ArrayList<>();
        for (String chiave : it) {
            if (!segnaposto(italiano.t(chiave)).equals(segnaposto(inglese.t(chiave)))) {
                diversi.add(chiave);
            }
        }
        assertEquals(List.of(), diversi, "segnaposto diversi tra italiano e inglese");
    }

    @Test
    void nessunTestoVuotoNeUgualeAllaChiave() {
        for (Lingua lingua : Lingua.values()) {
            Messaggi msg = new Messaggi(lingua);
            for (String chiave : Messaggi.chiavi(lingua)) {
                String testo = msg.t(chiave);
                assertFalse(testo.isBlank(), lingua + " " + chiave);
                assertFalse(testo.contains("‹"), lingua + " " + chiave);
            }
        }
    }

    @Test
    void ogniChiaveUsataNelCodiceEsisteEOgniChiaveEUsata() throws IOException {
        String codice = codiceSorgente();
        Set<String> chiavi = Messaggi.chiavi(Lingua.ITALIANO);

        Set<String> letterali = trova(LETTERALE, codice);
        letterali.removeAll(NON_CHIAVI);
        Set<String> mancanti = letterali.stream()
                .filter(k -> !chiavi.contains(k) && !(chiavi.contains(k + ".uno") && chiavi.contains(k + ".molti")))
                .collect(Collectors.toCollection(TreeSet::new));
        assertEquals(Set.of(), mancanti, "chiavi usate nel codice ma assenti dalle traduzioni");

        Set<String> prefissi = trova(PREFISSO, codice);
        Set<String> inutilizzate = chiavi.stream()
                .filter(k -> !letterali.contains(k) && !letterali.contains(base(k)))
                .filter(k -> prefissi.stream().noneMatch(k::startsWith))
                .collect(Collectors.toCollection(TreeSet::new));
        assertEquals(Set.of(), inutilizzate, "chiavi tradotte ma mai usate");
    }

    @Test
    void leChiaviCostruiteDinamicamenteEsistono() {
        Messaggi msg = new Messaggi(Lingua.INGLESE);
        for (StatoVisita s : StatoVisita.values()) {
            assertTrue(msg.contiene(s.chiave()), s.chiave());
            String conteggio = "conteggio.stato." + s.name().toLowerCase(Locale.ROOT);
            assertTrue(msg.contiene(conteggio + ".uno") && msg.contiene(conteggio + ".molti"), conteggio);
        }
        for (FaseCiclo f : FaseCiclo.values()) {
            assertTrue(msg.contiene(f.chiave()), f.chiave());
            assertTrue(msg.contiene("fase.breve." + f.name().toLowerCase(Locale.ROOT)), f.name());
        }
        for (Ruolo r : Ruolo.values()) {
            assertTrue(msg.contiene(r.chiave()), r.chiave());
        }
    }

    @Test
    void formattaDateEPeriodiSecondoLaLingua() {
        Messaggi msg = new Messaggi(Lingua.ITALIANO);
        LocalDate data = LocalDate.of(2027, 1, 12);
        assertEquals("martedì 12 gennaio 2027", msg.dataLunga(data));
        assertEquals("gennaio 2027", msg.mese(YearMonth.of(2027, 1)));
        assertEquals("09:05", msg.ora(LocalTime.of(9, 5)));
        assertEquals("1 h 30 min", msg.durata(90));
        assertEquals("45 min", msg.durata(45));
        assertEquals("2 h", msg.durata(120));
        assertEquals(msg.t("fmt.tutti_i_giorni"), msg.giorni(EnumSet.allOf(DayOfWeek.class)));
        assertEquals(msg.t("fmt.tutto_l_anno"), msg.periodo(Periodo.TUTTO_L_ANNO));
        assertEquals("nov – feb", msg.periodo(new Periodo(MonthDay.of(11, 1), MonthDay.of(2, 28))));

        msg.imposta(Lingua.INGLESE);
        assertEquals(Lingua.INGLESE, msg.lingua());
        assertEquals("Tuesday 12 January 2027", msg.dataLunga(data));
        assertEquals("January 2027", msg.mese(YearMonth.of(2027, 1)));
        assertEquals("Mon, Wed, Sat",
                msg.giorni(EnumSet.of(DayOfWeek.SATURDAY, DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY)));
        assertEquals("Nov – Feb", msg.periodo(new Periodo(MonthDay.of(11, 1), MonthDay.of(2, 28))));
        assertEquals("Jun", msg.periodo(new Periodo(MonthDay.of(6, 1), MonthDay.of(6, 30))));
    }

    @Test
    void segnapostoPluraliEChiaviMancanti() {
        Messaggi msg = new Messaggi(Lingua.ITALIANO);
        assertEquals("‹non.esiste›", msg.t("non.esiste"));
        assertEquals("a b {2} {x} {}", Messaggi.sostituisci("{0} {1} {2} {x} {}", new String[]{"a", "b"}));
        assertTrue(msg.plurale("conteggio.stato.proposta", 1).startsWith("1 "));
        assertTrue(msg.plurale("conteggio.stato.proposta", 5).startsWith("5 "));
        // gli argomenti localizzabili e le date vengono tradotti a loro volta
        String errore = msg.t(new EccezioneDominio("err.iscrizione.visita_non_prenotabile", StatoVisita.CONFERMATA));
        assertTrue(errore.contains(msg.t(StatoVisita.CONFERMATA.chiave())), errore);
    }

    private static Set<String> segnaposto(String testo) {
        Set<String> trovati = new TreeSet<>();
        Matcher m = SEGNAPOSTO.matcher(testo);
        while (m.find()) {
            trovati.add(m.group(1));
        }
        return trovati;
    }

    private static Set<String> trova(Pattern pattern, String testo) {
        Set<String> trovati = new TreeSet<>();
        Matcher m = pattern.matcher(testo);
        while (m.find()) {
            trovati.add(m.group(1));
        }
        return trovati;
    }

    private static String base(String chiave) {
        return chiave.endsWith(".uno") || chiave.endsWith(".molti") ? chiave.substring(0, chiave.lastIndexOf('.')) : chiave;
    }

    private static String codiceSorgente() throws IOException {
        try (Stream<Path> file = Files.walk(Path.of("src", "main", "java"))) {
            return file.filter(p -> p.toString().endsWith(".java"))
                    .map(p -> {
                        try {
                            return Files.readString(p, StandardCharsets.UTF_8);
                        } catch (IOException e) {
                            throw new UncheckedIOException(e);
                        }
                    })
                    .collect(Collectors.joining("\n"));
        }
    }
}
