package it.unibs.ingsw.visite.model;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Territorio in cui si trovano i luoghi visitabili: una provincia e l'elenco dei comuni ammessi.
 * Viene definito una sola volta, alla configurazione iniziale del sistema.
 */
public final class AmbitoTerritoriale extends Entita {

    private final String provincia;
    private final List<Comune> comuni;

    public AmbitoTerritoriale(long id, String provincia, List<Comune> comuni) {
        super(id);
        this.provincia = Validazione.testo(provincia, "campo.provincia", Validazione.MAX_NOME);
        if (comuni == null || comuni.isEmpty()) {
            throw new EccezioneDominio("err.ambito.nessun_comune");
        }
        List<Comune> ordinati = new ArrayList<>(comuni);
        ordinati.sort(Comparator.comparing(c -> c.nome().toLowerCase(Locale.ROOT)));
        for (int i = 1; i < ordinati.size(); i++) {
            if (Validazione.stessoNome(ordinati.get(i - 1).nome(), ordinati.get(i).nome())) {
                throw new EccezioneDominio("err.ambito.comune_duplicato", ordinati.get(i).nome());
            }
        }
        this.comuni = List.copyOf(ordinati);
    }

    public String provincia() {
        return provincia;
    }

    /** @return i comuni in ordine alfabetico (lista non modificabile) */
    public List<Comune> comuni() {
        return comuni;
    }

    public Optional<Comune> comune(String nome) {
        return comuni.stream().filter(c -> Validazione.stessoNome(c.nome(), nome)).findFirst();
    }

    public boolean contiene(Comune comune) {
        return comuni.contains(comune);
    }
}
