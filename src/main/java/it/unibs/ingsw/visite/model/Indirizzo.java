package it.unibs.ingsw.visite.model;

import java.util.Objects;

/** Collocazione geografica di un luogo. Il comune deve appartenere all'ambito territoriale. */
public record Indirizzo(TipoStrada tipoStrada, String nomeStrada, String civico, Comune comune) {

    public Indirizzo {
        Objects.requireNonNull(tipoStrada, "tipoStrada");
        Objects.requireNonNull(comune, "comune");
        nomeStrada = Validazione.testo(nomeStrada, "campo.strada", Validazione.MAX_NOME);
        civico = Validazione.testoOpzionale(civico, "campo.civico", 10);
    }

    /** Es. "Piazza della Loggia 1, 25121 Brescia" (oppure "... snc" se manca il civico). */
    public String formatta() {
        String numero = civico.isEmpty() ? "snc" : civico;
        return tipoStrada.etichetta() + " " + nomeStrada + " " + numero + ", " + comune.cap() + " " + comune.nome();
    }

    @Override
    public String toString() {
        return formatta();
    }
}
