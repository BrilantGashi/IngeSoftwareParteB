package it.unibs.ingsw.visite.app;

import it.unibs.ingsw.visite.model.Localizzabile;

import java.io.Serial;

/** Opzione della riga di comando o del file di configurazione non valida. */
public final class EccezioneConfigurazione extends RuntimeException implements Localizzabile {

    @Serial
    private static final long serialVersionUID = 1L;

    private final String chiave;
    private final transient Object[] argomenti;

    public EccezioneConfigurazione(String chiave, Object... argomenti) {
        super(chiave);
        this.chiave = chiave;
        this.argomenti = argomenti.clone();
    }

    @Override
    public String chiave() {
        return chiave;
    }

    @Override
    public Object[] argomenti() {
        return argomenti.clone();
    }
}
