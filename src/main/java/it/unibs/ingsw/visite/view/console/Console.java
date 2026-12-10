package it.unibs.ingsw.visite.view.console;

import it.unibs.ingsw.visite.i18n.Messaggi;

import java.time.DateTimeException;
import java.time.LocalTime;
import java.time.MonthDay;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Kit di interfaccia testuale: messaggi, riquadri, tabelle, menu e richieste di input validate.
 * <p>
 * Non contiene logica applicativa e non conosce il dominio: riceve testi già tradotti e restituisce
 * valori già controllati sintatticamente (numeri nell'intervallo, orari, date...). Ogni richiesta
 * ripete la domanda finché la risposta non è valida; la parola "annulla" (o "cancel") interrompe
 * l'operazione in corso con una {@link OperazioneAnnullataException}.
 */
public final class Console {

    public static final String MARGINE = "  ";

    private static final Pattern ORA = Pattern.compile("(\\d{1,2})(?:[:.](\\d{2}))?");
    private static final Pattern GIORNO_MESE = Pattern.compile("(\\d{1,2})[/.\\-](\\d{1,2})");
    private static final Pattern INTERVALLO = Pattern.compile("(\\d{1,4})(?:-(\\d{1,4}))?");
    private static final Set<String> SI = Set.of("s", "si", "sì", "y", "yes");
    private static final Set<String> NO = Set.of("n", "no");
    private static final Set<String> PAROLE_ANNULLA = Set.of("annulla", "cancel");

    private final Terminale terminale;
    private final Stile stile;
    private final Simboli simboli;
    private final Messaggi msg;
    private final int larghezza;

    public Console(Terminale terminale, Stile stile, Simboli simboli, Messaggi msg, int larghezza) {
        this.terminale = Objects.requireNonNull(terminale, "terminale");
        this.stile = Objects.requireNonNull(stile, "stile");
        this.simboli = Objects.requireNonNull(simboli, "simboli");
        this.msg = Objects.requireNonNull(msg, "msg");
        this.larghezza = larghezza;
    }

    public Stile stile() {
        return stile;
    }

    public Simboli simboli() {
        return simboli;
    }

    public Messaggi msg() {
        return msg;
    }

    /** Larghezza disponibile all'interno dei margini. */
    public int larghezzaUtile() {
        return larghezza - 2 * MARGINE.length();
    }

    // =================================================================== uscita

    public void riga() {
        terminale.scriviRiga("");
    }

    public void scrivi(String testo) {
        terminale.scriviRiga(MARGINE + testo);
    }

    public void righe(List<String> righe) {
        righe.forEach(this::scrivi);
    }

    /** Testo lungo spezzato sulla larghezza del terminale. */
    public void paragrafo(String testo) {
        Testo.aCapo(testo, larghezzaUtile()).forEach(this::scrivi);
    }

    /** Testo secondario, attenuato. */
    public void nota(String testo) {
        Testo.aCapo(testo, larghezzaUtile()).forEach(r -> scrivi(stile.attenuato(r)));
    }

    public void successo(String testo) {
        messaggio(stile.verdeGrassetto(simboli.spunta()), testo);
    }

    public void errore(String testo) {
        messaggio(stile.rossoGrassetto(simboli.croce()), stile.rosso(testo));
    }

    public void avviso(String testo) {
        messaggio(stile.gialloGrassetto(simboli.avviso()), testo);
    }

    public void info(String testo) {
        messaggio(stile.cianoGrassetto(simboli.info()), testo);
    }

    private void messaggio(String simbolo, String testo) {
        List<String> righe = Testo.aCapo(Testo.senzaStile(testo), larghezzaUtile() - 2);
        boolean conStile = !testo.equals(Testo.senzaStile(testo));
        if (conStile && righe.size() == 1) {
            scrivi(simbolo + " " + testo);
            return;
        }
        for (int i = 0; i < righe.size(); i++) {
            scrivi((i == 0 ? simbolo : " ") + " " + righe.get(i));
        }
    }

    public void elenco(List<String> voci) {
        for (String voce : voci) {
            righe(conRientro(stile.ciano(simboli.punto()) + " ", voce, larghezzaUtile()));
        }
    }

    /**
     * Testo preceduto da un prefisso (un punto elenco, un numero): se è troppo lungo va a capo,
     * allineato dopo il prefisso. Andando a capo il testo perde lo stile.
     */
    private List<String> conRientro(String prefisso, String testo, int larghezza) {
        int rientro = Testo.larghezza(prefisso);
        int spazio = Math.max(10, larghezza - rientro);
        if (Testo.larghezza(testo) <= spazio) {
            return List.of(prefisso + testo);
        }
        List<String> righe = Testo.aCapo(Testo.senzaStile(testo), spazio);
        List<String> out = new ArrayList<>();
        for (int i = 0; i < righe.size(); i++) {
            out.add((i == 0 ? prefisso : " ".repeat(rientro)) + righe.get(i));
        }
        return out;
    }

    /** Coppie etichetta/valore allineate; i valori lunghi vanno a capo. */
    public void proprieta(List<Map.Entry<String, String>> coppie) {
        righeProprieta(coppie, larghezzaUtile()).forEach(this::scrivi);
    }

    /**
     * Righe di coppie etichetta/valore larghe al più {@code larghezza} caratteri, per esempio da
     * mettere in un riquadro. Un'etichetta vuota continua la voce precedente.
     */
    public List<String> righeProprieta(List<Map.Entry<String, String>> coppie, int larghezza) {
        int colonna = coppie.stream().mapToInt(e -> Testo.larghezza(e.getKey())).max().orElse(0);
        int spazioValore = Math.max(20, larghezza - colonna - 2);
        List<String> out = new ArrayList<>();
        for (Map.Entry<String, String> coppia : coppie) {
            String etichetta = stile.attenuato(Testo.adatta(coppia.getKey(), colonna, Allineamento.SINISTRA, ""));
            String valore = coppia.getValue();
            List<String> righe = Testo.larghezza(valore) <= spazioValore
                    ? List.of(valore) : Testo.aCapo(Testo.senzaStile(valore), spazioValore);
            for (int i = 0; i < righe.size(); i++) {
                out.add((i == 0 ? etichetta : " ".repeat(colonna)) + "  " + righe.get(i));
            }
        }
        return out;
    }

    public void tabella(Tabella tabella) {
        righe(tabella.rendi(simboli, stile, larghezzaUtile()).stream().map(this::bordiAttenuati).toList());
    }

    /** Titolo di sezione: "── Titolo ─────────". */
    public void sezione(String titolo) {
        riga();
        String o = simboli.orizzontale();
        int resto = Math.max(3, Math.min(larghezzaUtile(), 72) - Testo.larghezza(titolo) - 4);
        scrivi(stile.ciano(o + o) + " " + stile.cianoGrassetto(titolo) + " " + stile.ciano(o.repeat(resto)));
    }

    /** Riquadro con bordo e titolo facoltativo. */
    public void riquadro(String titolo, List<String> contenuto) {
        int interno = contenuto.stream().mapToInt(Testo::larghezza).max().orElse(0);
        if (titolo != null) {
            interno = Math.max(interno, Testo.larghezza(titolo) + 3);
        }
        interno = Math.min(interno, larghezzaUtile() - 4);
        String o = simboli.orizzontale();
        String alto;
        if (titolo != null) {
            String t = " " + titolo + " ";
            int resto = Math.max(0, interno + 1 - Testo.larghezza(t));
            alto = bordo(simboli.angoloAltoSinistra() + o) + stile.grassetto(t) + bordo(o.repeat(resto) + simboli.angoloAltoDestra());
        } else {
            alto = bordo(simboli.angoloAltoSinistra() + o.repeat(interno + 2) + simboli.angoloAltoDestra());
        }
        scrivi(alto);
        String v = bordo(simboli.verticale());
        for (String r : contenuto) {
            scrivi(v + " " + Testo.adatta(r, interno, Allineamento.SINISTRA, simboli.ellissi()) + " " + v);
        }
        scrivi(bordo(simboli.angoloBassoSinistra() + o.repeat(interno + 2) + simboli.angoloBassoDestra()));
    }

    /** Insegna con il nome dell'applicazione: grande se il terminale è abbastanza largo e supporta Unicode. */
    public void insegna() {
        boolean grande = simboli.unicode() && larghezzaUtile() >= Insegna.LARGHEZZA_GRANDE;
        List<String> righe = grande ? Insegna.GRANDE : Insegna.COMPATTA;
        riga();
        for (int i = 0; i < righe.size(); i++) {
            double posizione = righe.size() == 1 ? 0 : (double) i / (righe.size() - 1);
            String r = righe.get(i);
            scrivi(posizione < 0.34 ? stile.cianoGrassetto(r) : posizione < 0.67 ? stile.blu(r) : stile.magenta(r));
        }
    }

    private String bordo(String testo) {
        return stile.grigio(testo);
    }

    private String bordiAttenuati(String rigaTabella) {
        if (!stile.attivo()) {
            return rigaTabella;
        }
        String v = simboli.verticale();
        if (!rigaTabella.startsWith(v)) {
            return bordo(rigaTabella);
        }
        return rigaTabella.replace(v, bordo(v));
    }

    // =================================================================== ingresso

    /** Mostra la domanda e restituisce la risposta (senza spazi iniziali/finali, eventualmente vuota). */
    public String leggi(String domanda) {
        terminale.scrivi(MARGINE + stile.cianoGrassetto(simboli.prompt()) + " " + domanda + " ");
        String risposta = terminale.leggiRiga().strip();
        if (PAROLE_ANNULLA.contains(risposta.toLowerCase(Locale.ROOT))) {
            throw new OperazioneAnnullataException();
        }
        return risposta;
    }

    public String chiediTesto(String domanda) {
        while (true) {
            String risposta = leggi(domanda);
            if (!risposta.isEmpty()) {
                return risposta;
            }
            errore(msg.t("err.input.vuoto"));
        }
    }

    /** @return il testo, o vuoto se l'utente preme solo Invio */
    public Optional<String> chiediTestoFacoltativo(String domanda) {
        String risposta = leggi(domanda);
        return risposta.isEmpty() ? Optional.empty() : Optional.of(risposta);
    }

    public int chiediIntero(String domanda, int minimo, int massimo) {
        while (true) {
            OptionalInt n = intero(leggi(domanda), minimo, massimo);
            if (n.isPresent()) {
                return n.getAsInt();
            }
            errore(msg.t("err.input.intero", minimo, massimo));
        }
    }

    /** @return il numero, o vuoto se l'utente preme solo Invio */
    public OptionalInt chiediInteroFacoltativo(String domanda, int minimo, int massimo) {
        while (true) {
            String risposta = leggi(domanda);
            if (risposta.isEmpty()) {
                return OptionalInt.empty();
            }
            OptionalInt n = intero(risposta, minimo, massimo);
            if (n.isPresent()) {
                return n;
            }
            errore(msg.t("err.input.intero", minimo, massimo));
        }
    }

    public boolean chiediConferma(String domanda) {
        while (true) {
            String risposta = leggi(domanda + " " + stile.attenuato(msg.t("input.si_no"))).toLowerCase(Locale.ROOT);
            if (SI.contains(risposta)) {
                return true;
            }
            if (NO.contains(risposta)) {
                return false;
            }
            errore(msg.t("err.input.si_no"));
        }
    }

    public LocalTime chiediOra(String domanda) {
        while (true) {
            Optional<LocalTime> ora = ora(leggi(domanda + " " + stile.attenuato(msg.t("input.formato_ora")) + ":"));
            if (ora.isPresent()) {
                return ora.get();
            }
            errore(msg.t("err.input.ora"));
        }
    }

    public MonthDay chiediGiornoMese(String domanda) {
        while (true) {
            Optional<MonthDay> giorno = giornoMese(leggi(domanda + " " + stile.attenuato(msg.t("input.formato_giorno_mese")) + ":"));
            if (giorno.isPresent()) {
                return giorno.get();
            }
            errore(msg.t("err.input.giorno_mese"));
        }
    }

    /** La password non viene mostrata durante la digitazione (se il terminale lo consente). */
    public String chiediPassword(String domanda) {
        terminale.scrivi(MARGINE + stile.cianoGrassetto(simboli.prompt()) + " " + domanda + " ");
        String password = terminale.leggiPassword();
        if (PAROLE_ANNULLA.contains(password.strip().toLowerCase(Locale.ROOT))) {
            throw new OperazioneAnnullataException();
        }
        return password;
    }

    /** Selezione multipla di numeri: "1 3 5-7" oppure "1,2". */
    public SortedSet<Integer> chiediSelezione(String domanda, int minimo, int massimo) {
        while (true) {
            Optional<SortedSet<Integer>> selezione = selezione(leggi(domanda), minimo, massimo);
            if (selezione.isPresent() && !selezione.get().isEmpty()) {
                return selezione.get();
            }
            errore(msg.t("err.input.selezione", minimo, massimo));
        }
    }

    /** Elenco numerato tra cui scegliere; 0 annulla la scelta. */
    public <T> Optional<T> scegli(String domanda, List<T> opzioni, Function<T, String> etichetta) {
        if (opzioni.isEmpty()) {
            return Optional.empty();
        }
        int cifre = String.valueOf(opzioni.size()).length();
        for (int i = 0; i < opzioni.size(); i++) {
            righe(conRientro(MARGINE + stile.cianoGrassetto(numero(i + 1, cifre)) + "  ",
                    etichetta.apply(opzioni.get(i)), larghezzaUtile()));
        }
        scrivi(MARGINE + stile.attenuato(numero(0, cifre) + "  " + msg.t("input.voce_annulla")));
        int scelta = chiediIntero(domanda, 0, opzioni.size());
        return scelta == 0 ? Optional.empty() : Optional.of(opzioni.get(scelta - 1));
    }

    /** Mostra il menu e restituisce l'azione della voce scelta, o vuoto per la voce 0 (uscita). */
    public Optional<Runnable> menu(Menu menu) {
        List<Menu.Voce> voci = new ArrayList<>();
        List<String> contenuto = new ArrayList<>();
        int cifre = String.valueOf(menu.voci().size()).length();
        boolean gruppi = false;
        for (Menu.Elemento elemento : menu.elementi()) {
            if (elemento instanceof Menu.Gruppo gruppo) {
                if (!contenuto.isEmpty()) {
                    contenuto.add("");
                }
                gruppi = true;
                contenuto.add(stile.attenuato(gruppo.titolo().toUpperCase(msg.locale())));
            } else if (elemento instanceof Menu.ElementoVoce ev) {
                Menu.Voce voce = ev.voce();
                voci.add(voce);
                String marcatore = voce.evidenziata() ? stile.gialloGrassetto(simboli.corrente()) : " ";
                String prefisso = marcatore + " " + stile.cianoGrassetto(numero(voci.size(), cifre)) + "  ";
                String etichetta = voce.evidenziata() ? stile.grassetto(voce.etichetta()) : voce.etichetta();
                String nota = voce.nota() == null ? ""
                        : stile.attivo() ? stile.attenuato(voce.nota()) : "(" + voce.nota() + ")";
                int interno = larghezzaUtile() - 4;
                String completa = nota.isEmpty() ? etichetta : etichetta + "  " + nota;
                if (nota.isEmpty() || Testo.larghezza(prefisso + completa) <= interno) {
                    contenuto.addAll(conRientro(prefisso, completa, interno));
                } else {
                    // la nota non ci sta accanto alla voce: va sulla riga sotto
                    contenuto.addAll(conRientro(prefisso, etichetta, interno));
                    contenuto.addAll(conRientro(" ".repeat(Testo.larghezza(prefisso)), nota, interno));
                }
            }
        }
        if (gruppi) {
            contenuto.add("");
        }
        contenuto.add("  " + stile.cianoGrassetto(numero(0, cifre)) + "  " + menu.voceUscita());
        riga();
        riquadro(menu.titolo(), contenuto);
        int scelta = chiediIntero(msg.t("input.scelta"), 0, voci.size());
        return scelta == 0 ? Optional.empty() : Optional.of(voci.get(scelta - 1).azione());
    }

    private static String numero(int n, int cifre) {
        return String.format("%" + cifre + "d", n);
    }

    // =================================================================== analisi dell'input

    static OptionalInt intero(String testo, int minimo, int massimo) {
        try {
            int n = Integer.parseInt(testo.strip());
            return n >= minimo && n <= massimo ? OptionalInt.of(n) : OptionalInt.empty();
        } catch (NumberFormatException e) {
            return OptionalInt.empty();
        }
    }

    static Optional<LocalTime> ora(String testo) {
        Matcher m = ORA.matcher(testo.strip());
        if (!m.matches()) {
            return Optional.empty();
        }
        int ore = Integer.parseInt(m.group(1));
        int minuti = m.group(2) == null ? 0 : Integer.parseInt(m.group(2));
        return ore <= 23 && minuti <= 59 ? Optional.of(LocalTime.of(ore, minuti)) : Optional.empty();
    }

    static Optional<MonthDay> giornoMese(String testo) {
        Matcher m = GIORNO_MESE.matcher(testo.strip());
        if (!m.matches()) {
            return Optional.empty();
        }
        try {
            return Optional.of(MonthDay.of(Integer.parseInt(m.group(2)), Integer.parseInt(m.group(1))));
        } catch (DateTimeException e) {
            return Optional.empty();
        }
    }

    /** Interpreta "1 3 5-7" (anche con virgole); vuoto se la sintassi non è valida o fuori intervallo. */
    public static Optional<SortedSet<Integer>> selezione(String testo, int minimo, int massimo) {
        SortedSet<Integer> numeri = new TreeSet<>();
        for (String parte : testo.strip().split("[\\s,;]+")) {
            if (parte.isEmpty()) {
                continue;
            }
            Matcher m = INTERVALLO.matcher(parte);
            if (!m.matches()) {
                return Optional.empty();
            }
            int da = Integer.parseInt(m.group(1));
            int a = m.group(2) == null ? da : Integer.parseInt(m.group(2));
            if (da > a || da < minimo || a > massimo) {
                return Optional.empty();
            }
            for (int i = da; i <= a; i++) {
                numeri.add(i);
            }
        }
        return Optional.of(numeri);
    }
}
