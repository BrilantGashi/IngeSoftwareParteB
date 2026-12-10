package it.unibs.ingsw.visite.model;

import java.util.regex.Pattern;

/** Comune facente parte dell'ambito territoriale, con il suo codice di avviamento postale. */
public final class Comune extends Entita {

    private static final Pattern CAP = Pattern.compile("\\d{5}");

    private final String nome;
    private final String cap;

    public Comune(long id, String nome, String cap) {
        super(id);
        this.nome = Validazione.testo(nome, "campo.comune", Validazione.MAX_NOME);
        String c = cap == null ? "" : cap.strip();
        if (!CAP.matcher(c).matches()) {
            throw new EccezioneDominio("err.cap.formato", c);
        }
        this.cap = c;
    }

    public String nome() {
        return nome;
    }

    /** Il CAP è una stringa: "02100" deve conservare lo zero iniziale. */
    public String cap() {
        return cap;
    }

    @Override
    public String toString() {
        return cap + " " + nome;
    }
}
