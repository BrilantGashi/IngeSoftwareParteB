package it.unibs.ingsw.visite.model;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Pure Fabrication che calcola il piano delle visite di un mese.
 * <p>
 * Per ogni giorno del mese successivo a oggi e non precluso, e per ogni tipo di visita attivo
 * programmabile in quel giorno, crea una visita se:
 * <ul>
 *   <li>non esiste già una visita dello stesso tipo nello stesso giorno;</li>
 *   <li>nello stesso luogo non c'è un'altra visita in un orario sovrapposto;</li>
 *   <li>almeno un volontario del tipo è disponibile e non guida già un'altra visita quel giorno.</li>
 * </ul>
 * Tra i volontari idonei sceglie quello con meno visite assegnate nel mese (a parità, per username),
 * così il carico è distribuito equamente. Il calcolo è deterministico e non modifica il sistema.
 */
public final class GeneratorePiano {

    private static final Comparator<TipoVisita> ORDINE_TIPI = Comparator.comparing(TipoVisita::oraInizio)
            .thenComparing(TipoVisita::titolo, String.CASE_INSENSITIVE_ORDER);

    public List<Visita> genera(Sistema sistema, YearMonth mese, LocalDate oggi) {
        List<TipoVisita> tipi = sistema.corpoDati().tipiAttivi().stream().sorted(ORDINE_TIPI).toList();
        Map<Volontario, Integer> carico = new HashMap<>();
        for (Visita esistente : sistema.archivio().nelMese(mese)) {
            carico.merge(esistente.guida(), 1, Integer::sum);
        }

        List<Visita> nuove = new ArrayList<>();
        for (LocalDate giorno = mese.atDay(1); !giorno.isAfter(mese.atEndOfMonth()); giorno = giorno.plusDays(1)) {
            if (!giorno.isAfter(oggi) || sistema.calendario().preclusa(giorno)) {
                continue;
            }
            List<Visita> delGiorno = new ArrayList<>(sistema.archivio().nelGiorno(giorno));
            Set<Volontario> impegnati = new HashSet<>();
            delGiorno.forEach(v -> impegnati.add(v.guida()));

            for (TipoVisita tipo : tipi) {
                if (!pianificabile(tipo, giorno, delGiorno)) {
                    continue;
                }
                final LocalDate data = giorno;
                Optional<Volontario> guida = tipo.volontariAttivi().stream()
                        .filter(v -> v.disponibileIl(data) && !impegnati.contains(v))
                        .min(Comparator.comparingInt((Volontario v) -> carico.getOrDefault(v, 0))
                                .thenComparing(Volontario::username));
                if (guida.isPresent()) {
                    Visita visita = new Visita(0, tipo, giorno, guida.get(), StatoVisita.PROPOSTA);
                    nuove.add(visita);
                    delGiorno.add(visita);
                    impegnati.add(guida.get());
                    carico.merge(guida.get(), 1, Integer::sum);
                }
            }
        }
        return nuove;
    }

    private static boolean pianificabile(TipoVisita tipo, LocalDate giorno, List<Visita> delGiorno) {
        if (!tipo.programmabileIl(giorno)) {
            return false;
        }
        for (Visita v : delGiorno) {
            boolean stessoTipo = v.tipo() == tipo;
            boolean sovrapposta = v.luogo() == tipo.luogo() && v.tipo().orarioSiSovrapponeA(tipo);
            if (stessoTipo || sovrapposta) {
                return false;
            }
        }
        return true;
    }
}
