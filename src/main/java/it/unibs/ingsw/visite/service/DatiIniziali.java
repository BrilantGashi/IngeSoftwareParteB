package it.unibs.ingsw.visite.service;

import it.unibs.ingsw.visite.model.DatiTipoVisita;
import it.unibs.ingsw.visite.model.TipoStrada;

import java.util.List;
import java.util.Locale;

/**
 * Descrizione completa del corpo dati iniziale, indipendente da come è stata ottenuta
 * (file XML, dati dimostrativi...). Viene trasformata in entità del dominio da {@link ServizioCorpoDati}.
 */
public record DatiIniziali(String provincia,
                           List<Comune> comuni,
                           int maxPersonePerIscrizione,
                           List<Luogo> luoghi) {

    public DatiIniziali {
        comuni = List.copyOf(comuni);
        luoghi = List.copyOf(luoghi);
    }

    public record Comune(String nome, String cap) {
    }

    public record Luogo(String nome, String descrizione, TipoStrada tipoStrada, String nomeStrada,
                        String civico, String comune, List<TipoVisita> tipi) {
        public Luogo {
            tipi = List.copyOf(tipi);
        }
    }

    public record TipoVisita(DatiTipoVisita dati, List<Volontario> volontari) {
        public TipoVisita {
            volontari = List.copyOf(volontari);
        }
    }

    /** @param passwordIniziale facoltativa: se assente coincide con lo username (da cambiare al primo accesso) */
    public record Volontario(String username, String passwordIniziale) {
    }

    public int numeroTipi() {
        return luoghi.stream().mapToInt(l -> l.tipi().size()).sum();
    }

    public long numeroVolontari() {
        return luoghi.stream()
                .flatMap(l -> l.tipi().stream())
                .flatMap(t -> t.volontari().stream())
                .map(v -> v.username().strip().toLowerCase(Locale.ROOT))
                .distinct()
                .count();
    }
}
