package it.unibs.ingsw.visite.view.console;

/** Caratteri grafici dell'interfaccia, in versione Unicode o ASCII per i terminali più limitati. */
public record Simboli(
        String angoloAltoSinistra,
        String angoloAltoDestra,
        String angoloBassoSinistra,
        String angoloBassoDestra,
        String orizzontale,
        String verticale,
        String giuntoSinistra,
        String giuntoDestra,
        String giuntoAlto,
        String giuntoBasso,
        String incrocio,
        String punto,
        String prompt,
        String freccia,
        String spunta,
        String croce,
        String avviso,
        String info,
        String pieno,
        String vuoto,
        String corrente,
        String ellissi,
        String precluso,
        String inattivo,
        boolean unicode) {

    public static final Simboli UNICODE = new Simboli(
            "╭", "╮", "╰", "╯", "─", "│", "├", "┤", "┬", "┴", "┼",
            "•", "›", "→", "✔", "✘", "!", "•", "●", "○", "▶", "…", "×", "·", true);

    public static final Simboli ASCII = new Simboli(
            "+", "+", "+", "+", "-", "|", "+", "+", "+", "+", "+",
            "*", ">", "->", "+", "x", "!", "*", "*", "o", ">", "...", "x", ".", false);
}
