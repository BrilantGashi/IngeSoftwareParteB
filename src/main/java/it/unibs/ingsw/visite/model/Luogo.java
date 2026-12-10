package it.unibs.ingsw.visite.model;

import java.util.Objects;

/** Luogo visitabile (museo, chiesa, parco...) all'interno dell'ambito territoriale. */
public final class Luogo extends Entita {

    private final String nome;
    private final String descrizione;
    private final Indirizzo indirizzo;
    private boolean attivo;

    public Luogo(long id, String nome, String descrizione, Indirizzo indirizzo, boolean attivo) {
        super(id);
        this.nome = Validazione.testo(nome, "campo.nome", Validazione.MAX_NOME);
        this.descrizione = Validazione.testo(descrizione, "campo.descrizione", Validazione.MAX_DESCRIZIONE);
        this.indirizzo = Objects.requireNonNull(indirizzo, "indirizzo");
        this.attivo = attivo;
    }

    public String nome() {
        return nome;
    }

    public String descrizione() {
        return descrizione;
    }

    public Indirizzo indirizzo() {
        return indirizzo;
    }

    public boolean attivo() {
        return attivo;
    }

    /** Rimozione logica: il luogo resta nello storico delle visite già svolte. */
    public void disattiva() {
        attivo = false;
    }

    @Override
    public String toString() {
        return nome;
    }
}
