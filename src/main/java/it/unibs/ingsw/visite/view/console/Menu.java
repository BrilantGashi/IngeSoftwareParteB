package it.unibs.ingsw.visite.view.console;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Menu a voci numerate, organizzate in gruppi. Ogni voce porta con sé l'azione da eseguire
 * (Command): il controller costruisce il menu, la {@link Console} lo mostra e restituisce l'azione scelta.
 * La voce 0 è sempre quella di uscita.
 */
public final class Menu {

    /** Voce selezionabile. Una voce evidenziata è il prossimo passo consigliato all'utente. */
    public record Voce(String etichetta, String nota, Runnable azione, boolean evidenziata) {
        public Voce {
            Objects.requireNonNull(etichetta, "etichetta");
            Objects.requireNonNull(azione, "azione");
        }
    }

    /** Elemento del menu: un'intestazione di gruppo oppure una voce. */
    sealed interface Elemento permits Gruppo, ElementoVoce {
    }

    record Gruppo(String titolo) implements Elemento {
    }

    record ElementoVoce(Voce voce) implements Elemento {
    }

    private final String titolo;
    private final String voceUscita;
    private final List<Elemento> elementi = new ArrayList<>();

    public Menu(String titolo, String voceUscita) {
        this.titolo = Objects.requireNonNull(titolo, "titolo");
        this.voceUscita = Objects.requireNonNull(voceUscita, "voceUscita");
    }

    public Menu gruppo(String titoloGruppo) {
        elementi.add(new Gruppo(titoloGruppo));
        return this;
    }

    public Menu voce(String etichetta, Runnable azione) {
        return voce(etichetta, null, azione);
    }

    public Menu voce(String etichetta, String nota, Runnable azione) {
        elementi.add(new ElementoVoce(new Voce(etichetta, nota, azione, false)));
        return this;
    }

    public Menu voceEvidenziata(String etichetta, String nota, Runnable azione) {
        elementi.add(new ElementoVoce(new Voce(etichetta, nota, azione, true)));
        return this;
    }

    public String titolo() {
        return titolo;
    }

    public String voceUscita() {
        return voceUscita;
    }

    List<Elemento> elementi() {
        return List.copyOf(elementi);
    }

    public List<Voce> voci() {
        return elementi.stream()
                .filter(ElementoVoce.class::isInstance)
                .map(e -> ((ElementoVoce) e).voce())
                .toList();
    }
}
