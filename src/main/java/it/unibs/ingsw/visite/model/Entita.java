package it.unibs.ingsw.visite.model;

/**
 * Entità del dominio identificata da un id assegnato dallo strato di persistenza.
 * Un'entità appena creata ha id 0 finché non viene salvata.
 * L'uguaglianza è quella di identità: in memoria esiste una sola istanza per ogni entità.
 */
public abstract class Entita {

    private long id;

    protected Entita(long id) {
        if (id < 0) {
            throw new IllegalArgumentException("id negativo: " + id);
        }
        this.id = id;
    }

    public final long id() {
        return id;
    }

    public final boolean persistita() {
        return id > 0;
    }

    /**
     * Assegna l'id generato dal database.
     *
     * @pre !persistita() &amp;&amp; nuovoId &gt; 0
     * @post id() == nuovoId
     */
    public final void assegnaId(long nuovoId) {
        if (persistita()) {
            throw new IllegalStateException(getClass().getSimpleName() + " ha già l'id " + id);
        }
        if (nuovoId <= 0) {
            throw new IllegalArgumentException("id non valido: " + nuovoId);
        }
        this.id = nuovoId;
        assert persistita();
    }
}
