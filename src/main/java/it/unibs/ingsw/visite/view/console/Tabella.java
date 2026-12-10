package it.unibs.ingsw.visite.view.console;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Tabella testuale con bordi. Si adatta alla larghezza del terminale restringendo per prime
 * le colonne dichiarate comprimibili (tipicamente descrizioni e titoli lunghi).
 */
public final class Tabella {

    private static final int LARGHEZZA_MINIMA_COLONNA = 6;

    private record Colonna(String titolo, Allineamento allineamento, boolean comprimibile) {
    }

    private final List<Colonna> colonne = new ArrayList<>();
    private final List<List<String>> righe = new ArrayList<>();
    private final Set<Integer> separatori = new HashSet<>();

    public Tabella colonna(String titolo) {
        return colonna(titolo, Allineamento.SINISTRA, false);
    }

    public Tabella colonnaNumerica(String titolo) {
        return colonna(titolo, Allineamento.DESTRA, false);
    }

    public Tabella colonnaComprimibile(String titolo) {
        return colonna(titolo, Allineamento.SINISTRA, true);
    }

    public Tabella colonna(String titolo, Allineamento allineamento, boolean comprimibile) {
        if (!righe.isEmpty()) {
            throw new IllegalStateException("colonne da definire prima delle righe");
        }
        colonne.add(new Colonna(titolo, allineamento, comprimibile));
        return this;
    }

    public Tabella riga(String... celle) {
        return riga(Arrays.asList(celle));
    }

    public Tabella riga(List<String> celle) {
        if (celle.size() != colonne.size()) {
            throw new IllegalArgumentException("attese " + colonne.size() + " celle, ricevute " + celle.size());
        }
        righe.add(celle.stream().map(c -> c == null ? "" : c).toList());
        return this;
    }

    /** Traccia una linea di separazione dopo l'ultima riga inserita. */
    public Tabella separatore() {
        if (!righe.isEmpty()) {
            separatori.add(righe.size() - 1);
        }
        return this;
    }

    public boolean vuota() {
        return righe.isEmpty();
    }

    public int numeroRighe() {
        return righe.size();
    }

    public List<String> rendi(Simboli s, Stile stile, int larghezzaMassima) {
        int[] larghezze = new int[colonne.size()];
        for (int i = 0; i < colonne.size(); i++) {
            larghezze[i] = Testo.larghezza(colonne.get(i).titolo());
            for (List<String> riga : righe) {
                larghezze[i] = Math.max(larghezze[i], Testo.larghezza(riga.get(i)));
            }
        }
        restringi(larghezze, larghezzaMassima);

        List<String> out = new ArrayList<>();
        out.add(bordo(larghezze, s.angoloAltoSinistra(), s.giuntoAlto(), s.angoloAltoDestra(), s));
        List<String> intestazioni = colonne.stream().map(Colonna::titolo).toList();
        out.add(riga(intestazioni, larghezze, s, stile, true));
        out.add(bordo(larghezze, s.giuntoSinistra(), s.incrocio(), s.giuntoDestra(), s));
        for (int r = 0; r < righe.size(); r++) {
            out.add(riga(righe.get(r), larghezze, s, stile, false));
            if (separatori.contains(r) && r < righe.size() - 1) {
                out.add(bordo(larghezze, s.giuntoSinistra(), s.incrocio(), s.giuntoDestra(), s));
            }
        }
        out.add(bordo(larghezze, s.angoloBassoSinistra(), s.giuntoBasso(), s.angoloBassoDestra(), s));
        return out;
    }

    /** Restringe le colonne (prima le comprimibili, poi le più larghe) finché la tabella entra nello spazio. */
    private void restringi(int[] larghezze, int larghezzaMassima) {
        while (totale(larghezze) > larghezzaMassima) {
            int scelta = piuLarga(larghezze, true);
            if (scelta < 0) {
                scelta = piuLarga(larghezze, false);
            }
            if (scelta < 0) {
                return;
            }
            larghezze[scelta]--;
        }
    }

    private int piuLarga(int[] larghezze, boolean soloComprimibili) {
        int scelta = -1;
        for (int i = 0; i < larghezze.length; i++) {
            boolean ammessa = !soloComprimibili || colonne.get(i).comprimibile();
            if (ammessa && larghezze[i] > LARGHEZZA_MINIMA_COLONNA && (scelta < 0 || larghezze[i] > larghezze[scelta])) {
                scelta = i;
            }
        }
        return scelta;
    }

    private static int totale(int[] larghezze) {
        return Arrays.stream(larghezze).sum() + 3 * larghezze.length + 1;
    }

    private static String bordo(int[] larghezze, String sinistra, String giunto, String destra, Simboli s) {
        StringBuilder sb = new StringBuilder(sinistra);
        for (int i = 0; i < larghezze.length; i++) {
            sb.append(s.orizzontale().repeat(larghezze[i] + 2));
            sb.append(i < larghezze.length - 1 ? giunto : destra);
        }
        return sb.toString();
    }

    private String riga(List<String> celle, int[] larghezze, Simboli s, Stile stile, boolean intestazione) {
        StringBuilder sb = new StringBuilder(s.verticale());
        for (int i = 0; i < larghezze.length; i++) {
            Allineamento allineamento = intestazione ? Allineamento.SINISTRA : colonne.get(i).allineamento();
            String cella = Testo.adatta(celle.get(i), larghezze[i], allineamento, s.ellissi());
            sb.append(' ').append(intestazione ? stile.grassetto(cella) : cella).append(' ').append(s.verticale());
        }
        return sb.toString();
    }
}
