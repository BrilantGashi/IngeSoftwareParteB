package it.unibs.ingsw.visite.model;

import java.util.Arrays;
import java.util.Objects;

/**
 * Violazione di una regola del dominio (dato non valido, operazione non consentita nello stato attuale...).
 * Non contiene testo in una lingua specifica ma una chiave di messaggio: la View la traduce.
 */
public class EccezioneDominio extends RuntimeException implements Localizzabile {

    private final String chiave;
    private final transient Object[] argomenti;

    public EccezioneDominio(String chiave, Object... argomenti) {
        super(chiave);
        this.chiave = Objects.requireNonNull(chiave, "chiave");
        this.argomenti = argomenti == null ? new Object[0] : argomenti.clone();
    }

    @Override
    public String chiave() {
        return chiave;
    }

    @Override
    public Object[] argomenti() {
        return argomenti.clone();
    }

    @Override
    public String getMessage() {
        return argomenti.length == 0 ? chiave : chiave + " " + Arrays.toString(argomenti);
    }
}
