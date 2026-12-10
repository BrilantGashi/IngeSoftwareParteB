package it.unibs.ingsw.visite.view.console;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Tabella testuale con bordi, che si adatta alla larghezza del terminale senza perdere informazioni:
 * <ol>
 *     <li>se c'è spazio, ogni riga occupa una sola linea;</li>
 *     <li>altrimenti vanno a capo prima le intestazioni lunghe e poi il testo delle colonne di testo
 *     (titoli, nomi, elenchi), restringendo per prima la colonna più larga;</li>
 *     <li>se nemmeno così la tabella entra, viene mostrata come una serie di schede
 *     "etichetta  valore", una per riga.</li>
 * </ol>
 * Le righe di gruppo ({@link #gruppo(String)}) occupano tutta la larghezza e fanno da intestazione
 * alle righe che le seguono.
 */
public final class Tabella {

    /** Una colonna di testo non viene ristretta sotto questa larghezza: piuttosto si passa alle schede. */
    private static final int LARGHEZZA_MINIMA_TESTO = 10;
    /** Le parole più lunghe di così possono essere spezzate pur di restringere una colonna di testo. */
    private static final int PAROLA_MASSIMA = 16;

    private record Colonna(String titolo, Allineamento allineamento, boolean testo) {
    }

    private sealed interface Elemento permits Riga, Gruppo {
    }

    private record Riga(List<String> celle) implements Elemento {
    }

    private record Gruppo(String titolo) implements Elemento {
    }

    private final List<Colonna> colonne = new ArrayList<>();
    private final List<Elemento> elementi = new ArrayList<>();
    private final Set<Integer> separatori = new HashSet<>();

    /** Colonna dal contenuto breve, che non va mai a capo (date, orari, stati). */
    public Tabella colonna(String titolo) {
        return colonna(titolo, Allineamento.SINISTRA, false);
    }

    /** Colonna di numeri, allineati a destra. */
    public Tabella colonnaNumerica(String titolo) {
        return colonna(titolo, Allineamento.DESTRA, false);
    }

    /** Colonna di testo libero: se lo spazio non basta il contenuto va a capo, senza essere troncato. */
    public Tabella colonnaTesto(String titolo) {
        return colonna(titolo, Allineamento.SINISTRA, true);
    }

    public Tabella colonna(String titolo, Allineamento allineamento, boolean testo) {
        if (!elementi.isEmpty()) {
            throw new IllegalStateException("colonne da definire prima delle righe");
        }
        colonne.add(new Colonna(titolo, allineamento, testo));
        return this;
    }

    public Tabella riga(String... celle) {
        return riga(Arrays.asList(celle));
    }

    public Tabella riga(List<String> celle) {
        if (celle.size() != colonne.size()) {
            throw new IllegalArgumentException("attese " + colonne.size() + " celle, ricevute " + celle.size());
        }
        elementi.add(new Riga(celle.stream().map(c -> c == null ? "" : c).toList()));
        return this;
    }

    /** Riga di gruppo, estesa su tutte le colonne: fa da titolo alle righe che seguono. */
    public Tabella gruppo(String titolo) {
        elementi.add(new Gruppo(titolo == null ? "" : titolo));
        return this;
    }

    /** Traccia una linea di separazione dopo l'ultima riga inserita. */
    public Tabella separatore() {
        if (!elementi.isEmpty()) {
            separatori.add(elementi.size() - 1);
        }
        return this;
    }

    /** Vera se la tabella non ha righe di dati (le righe di gruppo non contano). */
    public boolean vuota() {
        return numeroRighe() == 0;
    }

    public int numeroRighe() {
        return (int) elementi.stream().filter(Riga.class::isInstance).count();
    }

    // ------------------------------------------------------------------ impaginazione

    /** Rende la tabella in righe di testo larghe al più {@code larghezzaMassima} caratteri. */
    public List<String> rendi(Simboli s, Stile stile, int larghezzaMassima) {
        int n = colonne.size();
        int[] larghezze = new int[n];
        int[] minime = new int[n];
        for (int i = 0; i < n; i++) {
            Colonna colonna = colonne.get(i);
            int celle = 0;
            int parola = parolaPiuLunga(colonna.titolo());
            for (Riga riga : righe()) {
                celle = Math.max(celle, Testo.larghezza(riga.celle().get(i)));
                if (colonna.testo()) {
                    parola = Math.max(parola, parolaPiuLunga(riga.celle().get(i)));
                }
            }
            larghezze[i] = Math.max(Testo.larghezza(colonna.titolo()), celle);
            minime[i] = colonna.testo()
                    ? Math.min(larghezze[i], Math.max(LARGHEZZA_MINIMA_TESTO, Math.min(parola, PAROLA_MASSIMA)))
                    : Math.max(celle, parola);
        }
        allargaPerIGruppi(larghezze, larghezzaMassima);
        // prima vanno a capo le intestazioni (una linea in più, una volta sola), poi il testo delle righe
        restringiIntestazioni(larghezze, minime, larghezzaMassima);
        restringiTesto(larghezze, minime, larghezzaMassima);
        if (totale(larghezze) > larghezzaMassima) {
            return schede(s, stile, larghezzaMassima);
        }
        return griglia(larghezze, s, stile);
    }

    private List<Riga> righe() {
        return elementi.stream().filter(Riga.class::isInstance).map(Riga.class::cast).toList();
    }

    /** I titoli dei gruppi non vanno a capo se basta allargare un po' l'ultima colonna. */
    private void allargaPerIGruppi(int[] larghezze, int larghezzaMassima) {
        int titolo = elementi.stream().filter(Gruppo.class::isInstance)
                .mapToInt(e -> Testo.larghezza(((Gruppo) e).titolo())).max().orElse(0);
        int mancanti = Math.min(titolo + 4, larghezzaMassima) - totale(larghezze);
        if (mancanti > 0 && larghezze.length > 0) {
            larghezze[larghezze.length - 1] += mancanti;
        }
    }

    /** Manda a capo le intestazioni delle colonne non di testo, a partire dalla più larga. */
    private void restringiIntestazioni(int[] larghezze, int[] minime, int larghezzaMassima) {
        while (totale(larghezze) > larghezzaMassima) {
            int scelta = -1;
            for (int i = 0; i < larghezze.length; i++) {
                if (!colonne.get(i).testo() && larghezze[i] > minime[i]
                        && (scelta < 0 || larghezze[i] > larghezze[scelta])) {
                    scelta = i;
                }
            }
            if (scelta < 0) {
                return;
            }
            larghezze[scelta]--;
        }
    }

    /**
     * Restringe le colonne di testo un carattere alla volta, scegliendo ogni volta quella che allunga
     * meno la tabella (a parità, la più larga): così va a capo il testo che "costa" meno righe.
     */
    private void restringiTesto(int[] larghezze, int[] minime, int larghezzaMassima) {
        List<Riga> righe = righe();
        while (totale(larghezze) > larghezzaMassima) {
            int scelta = -1;
            int altezzaScelta = Integer.MAX_VALUE;
            for (int i = 0; i < larghezze.length; i++) {
                if (!colonne.get(i).testo() || larghezze[i] <= minime[i]) {
                    continue;
                }
                larghezze[i]--;
                int altezza = altezzaTotale(righe, larghezze);
                larghezze[i]++;
                if (altezza < altezzaScelta || altezza == altezzaScelta && larghezze[i] > larghezze[scelta]) {
                    scelta = i;
                    altezzaScelta = altezza;
                }
            }
            if (scelta < 0) {
                return;
            }
            larghezze[scelta]--;
        }
    }

    /** Linee occupate da intestazioni e righe con le larghezze date. */
    private int altezzaTotale(List<Riga> righe, int[] larghezze) {
        int intestazione = 1;
        for (int i = 0; i < larghezze.length; i++) {
            intestazione = Math.max(intestazione, linee(colonne.get(i).titolo(), larghezze[i]).size());
        }
        int totale = intestazione;
        for (Riga riga : righe) {
            int altezza = 1;
            for (int i = 0; i < larghezze.length; i++) {
                if (colonne.get(i).testo()) {
                    altezza = Math.max(altezza, linee(riga.celle().get(i), larghezze[i]).size());
                }
            }
            totale += altezza;
        }
        return totale;
    }

    private static int totale(int[] larghezze) {
        return Arrays.stream(larghezze).sum() + 3 * larghezze.length + 1;
    }

    private static int parolaPiuLunga(String testo) {
        return Arrays.stream(Testo.senzaStile(testo).split("\\s+")).mapToInt(Testo::larghezza).max().orElse(0);
    }

    /** Il testo di una cella su una o più linee: lo stile si conserva solo se non serve andare a capo. */
    private static List<String> linee(String testo, int larghezza) {
        if (Testo.larghezza(testo) <= larghezza) {
            return List.of(testo);
        }
        return Testo.aCapo(Testo.senzaStile(testo), larghezza);
    }

    // ------------------------------------------------------------------ griglia

    private List<String> griglia(int[] larghezze, Simboli s, Stile stile) {
        int n = colonne.size();
        List<List<List<String>>> contenuti = new ArrayList<>();
        // se la prima colonna può andare a capo, una linea tra le righe evita di confonderle
        boolean separaRighe = false;
        for (Elemento e : elementi) {
            if (e instanceof Riga riga) {
                List<List<String>> celle = new ArrayList<>();
                for (int i = 0; i < n; i++) {
                    celle.add(linee(riga.celle().get(i), larghezze[i]));
                }
                separaRighe |= altezza(celle) > 1 && colonne.get(0).testo();
                contenuti.add(celle);
            } else {
                contenuti.add(null);
            }
        }

        List<String> out = new ArrayList<>();
        out.add(bordo(larghezze, s.angoloAltoSinistra(), s.giuntoAlto(), s.angoloAltoDestra(), s));
        List<List<String>> intestazioni = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            intestazioni.add(linee(colonne.get(i).titolo(), larghezze[i]));
        }
        aggiungiLinee(out, intestazioni, larghezze, s, stile, true);

        int interno = totale(larghezze) - 4;
        for (int j = 0; j < elementi.size(); j++) {
            Elemento e = elementi.get(j);
            Elemento prima = j == 0 ? null : elementi.get(j - 1);
            if (e instanceof Gruppo) {
                out.add(prima instanceof Gruppo
                        ? pieno(interno, s.giuntoSinistra(), s.giuntoDestra(), s)
                        : bordo(larghezze, s.giuntoSinistra(), s.giuntoBasso(), s.giuntoDestra(), s));
            } else if (prima == null) {
                out.add(bordo(larghezze, s.giuntoSinistra(), s.incrocio(), s.giuntoDestra(), s));
            } else if (prima instanceof Gruppo) {
                out.add(bordo(larghezze, s.giuntoSinistra(), s.giuntoAlto(), s.giuntoDestra(), s));
            } else if (separaRighe || separatori.contains(j - 1)) {
                out.add(bordo(larghezze, s.giuntoSinistra(), s.incrocio(), s.giuntoDestra(), s));
            }
            if (e instanceof Gruppo gruppo) {
                for (String linea : linee(gruppo.titolo(), interno)) {
                    out.add(s.verticale() + " " + Testo.adatta(linea, interno, Allineamento.SINISTRA, s.ellissi())
                            + " " + s.verticale());
                }
            } else {
                aggiungiLinee(out, contenuti.get(j), larghezze, s, stile, false);
            }
        }

        Elemento ultimo = elementi.isEmpty() ? null : elementi.get(elementi.size() - 1);
        out.add(ultimo instanceof Gruppo
                ? pieno(interno, s.angoloBassoSinistra(), s.angoloBassoDestra(), s)
                : bordo(larghezze, s.angoloBassoSinistra(), s.giuntoBasso(), s.angoloBassoDestra(), s));
        return out;
    }

    private static int altezza(List<List<String>> celle) {
        return celle.stream().mapToInt(List::size).max().orElse(1);
    }

    private void aggiungiLinee(List<String> out, List<List<String>> celle, int[] larghezze, Simboli s, Stile stile,
                               boolean intestazione) {
        int altezza = altezza(celle);
        for (int k = 0; k < altezza; k++) {
            StringBuilder sb = new StringBuilder(s.verticale());
            for (int i = 0; i < larghezze.length; i++) {
                List<String> cella = celle.get(i);
                String testo = k < cella.size() ? cella.get(k) : "";
                Allineamento allineamento = intestazione ? Allineamento.SINISTRA : colonne.get(i).allineamento();
                String adattato = Testo.adatta(testo, larghezze[i], allineamento, s.ellissi());
                sb.append(' ').append(intestazione ? stile.grassetto(adattato) : adattato).append(' ').append(s.verticale());
            }
            out.add(sb.toString());
        }
    }

    private static String bordo(int[] larghezze, String sinistra, String giunto, String destra, Simboli s) {
        StringBuilder sb = new StringBuilder(sinistra);
        for (int i = 0; i < larghezze.length; i++) {
            sb.append(s.orizzontale().repeat(larghezze[i] + 2));
            sb.append(i < larghezze.length - 1 ? giunto : destra);
        }
        return sb.toString();
    }

    private static String pieno(int interno, String sinistra, String destra, Simboli s) {
        return sinistra + s.orizzontale().repeat(interno + 2) + destra;
    }

    // ------------------------------------------------------------------ schede

    /** Una scheda per riga, con le intestazioni come etichette: per i terminali stretti. */
    private List<String> schede(Simboli s, Stile stile, int larghezzaMassima) {
        int etichetta = Math.min(larghezzaMassima / 3,
                colonne.stream().mapToInt(c -> Testo.larghezza(c.titolo())).max().orElse(0));
        int spazioValore = Math.max(1, larghezzaMassima - 4 - etichetta - 2);
        int valore = 0;
        int gruppo = 0;
        for (Elemento e : elementi) {
            if (e instanceof Riga riga) {
                for (String cella : riga.celle()) {
                    valore = Math.max(valore, Math.min(spazioValore, Testo.larghezza(cella)));
                }
            } else {
                gruppo = Math.max(gruppo, Testo.larghezza(((Gruppo) e).titolo()));
            }
        }
        int interno = Math.min(larghezzaMassima - 4, Math.max(etichetta + 2 + valore, gruppo));
        int perValore = interno - etichetta - 2;

        List<String> out = new ArrayList<>();
        out.add(pieno(interno, s.angoloAltoSinistra(), s.angoloAltoDestra(), s));
        for (int j = 0; j < elementi.size(); j++) {
            if (j > 0) {
                out.add(pieno(interno, s.giuntoSinistra(), s.giuntoDestra(), s));
            }
            Elemento e = elementi.get(j);
            List<String> contenuto = new ArrayList<>();
            if (e instanceof Gruppo g) {
                contenuto.addAll(linee(g.titolo(), interno));
            } else {
                Riga riga = (Riga) e;
                for (int i = 0; i < colonne.size(); i++) {
                    String nome = stile.attenuato(Testo.adatta(colonne.get(i).titolo(), etichetta,
                            Allineamento.SINISTRA, s.ellissi()));
                    List<String> valori = linee(riga.celle().get(i), perValore);
                    for (int k = 0; k < valori.size(); k++) {
                        contenuto.add((k == 0 ? nome : " ".repeat(etichetta)) + "  " + valori.get(k));
                    }
                }
            }
            for (String linea : contenuto) {
                out.add(s.verticale() + " " + Testo.adatta(linea, interno, Allineamento.SINISTRA, s.ellissi())
                        + " " + s.verticale());
            }
        }
        out.add(pieno(interno, s.angoloBassoSinistra(), s.angoloBassoDestra(), s));
        return out;
    }
}
