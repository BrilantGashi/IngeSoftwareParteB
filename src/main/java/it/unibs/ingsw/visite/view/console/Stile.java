package it.unibs.ingsw.visite.view.console;

/**
 * Stili di testo con sequenze ANSI. Se i colori sono disattivati (terminale che non li supporta,
 * NO_COLOR, --no-color) ogni metodo restituisce il testo invariato.
 */
public final class Stile {

    private static final String ESC = "\u001B[";
    private static final String RESET = ESC + "0m";

    private final boolean attivo;

    public Stile(boolean attivo) {
        this.attivo = attivo;
    }

    public boolean attivo() {
        return attivo;
    }

    private String applica(String codice, String testo) {
        return attivo && !testo.isEmpty() ? ESC + codice + "m" + testo + RESET : testo;
    }

    public String grassetto(String testo) {
        return applica("1", testo);
    }

    public String attenuato(String testo) {
        return applica("2", testo);
    }

    public String corsivo(String testo) {
        return applica("3", testo);
    }

    public String rosso(String testo) {
        return applica("31", testo);
    }

    public String verde(String testo) {
        return applica("32", testo);
    }

    public String giallo(String testo) {
        return applica("33", testo);
    }

    public String blu(String testo) {
        return applica("34", testo);
    }

    public String magenta(String testo) {
        return applica("35", testo);
    }

    public String ciano(String testo) {
        return applica("36", testo);
    }

    public String grigio(String testo) {
        return applica("90", testo);
    }

    public String verdeGrassetto(String testo) {
        return applica("1;32", testo);
    }

    public String rossoGrassetto(String testo) {
        return applica("1;31", testo);
    }

    public String gialloGrassetto(String testo) {
        return applica("1;33", testo);
    }

    public String cianoGrassetto(String testo) {
        return applica("1;36", testo);
    }

    public String magentaGrassetto(String testo) {
        return applica("1;35", testo);
    }

    /** Testo in negativo colorato, per i "badge" di stato. */
    public String etichetta(String testo, Colore colore) {
        return applica("1;" + colore.codiceTesto, testo);
    }

    /** Colore di primo piano usato dalle etichette. */
    public enum Colore {
        ROSSO("31"), VERDE("32"), GIALLO("33"), BLU("34"), MAGENTA("35"), CIANO("36"), GRIGIO("90");

        private final String codiceTesto;

        Colore(String codiceTesto) {
            this.codiceTesto = codiceTesto;
        }
    }
}
