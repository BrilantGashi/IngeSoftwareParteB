package it.unibs.ingsw.visite.service;

import it.unibs.ingsw.visite.model.EccezioneDominio;
import it.unibs.ingsw.visite.model.Fruitore;
import it.unibs.ingsw.visite.model.Visita;
import it.unibs.ingsw.visite.model.Volontario;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * Popola un sistema vuoto con uno scenario realistico per provare subito l'applicazione:
 * corpo dati dimostrativo, disponibilità dei volontari, piano generato, iscrizioni aperte
 * e qualche prenotazione già effettuata. Tutte le password coincidono con lo username.
 * Lo scenario è deterministico (seme fisso) e usa esclusivamente i servizi applicativi.
 */
public final class ScenarioDemo {

    public static final List<String> FRUITORI = List.of("anna", "luca", "giulia", "marco");
    private static final long SEME = 20250916L;

    private final Servizi servizi;

    public ScenarioDemo(Servizi servizi) {
        this.servizi = servizi;
    }

    public void popola(DatiIniziali dati) {
        Random random = new Random(SEME);
        servizi.corpoDati().configura(dati, true);

        for (Volontario v : servizi.sistema().utenti().volontariAttivi()) {
            Set<LocalDate> scelti = servizi.disponibilita().giorniSelezionabili(v).stream()
                    .filter(d -> random.nextInt(100) < 65)
                    .collect(Collectors.toCollection(TreeSet::new));
            servizi.disponibilita().impostaDisponibilita(v, scelti);
        }
        servizi.ciclo().chiudiRaccoltaDisponibilita();
        List<Visita> piano = servizi.ciclo().generaPiano();
        servizi.ciclo().apriRaccoltaIscrizioni();

        List<Fruitore> fruitori = FRUITORI.stream()
                .map(u -> servizi.accesso().registraFruitore(u, u))
                .toList();
        int max = servizi.iscrizioni().maxPersonePerIscrizione();
        LocalDate oggi = servizi.ciclo().oggi();
        for (Visita visita : piano) {
            for (Fruitore fruitore : fruitori) {
                if (random.nextInt(100) < 18 && visita.prenotabile(oggi)) {
                    int persone = 1 + random.nextInt(Math.min(max, visita.postiLiberi()));
                    try {
                        servizi.iscrizioni().iscrivi(fruitore, visita, persone);
                    } catch (EccezioneDominio ignorata) {
                        // posti esauriti nel frattempo: si passa alla visita successiva
                    }
                }
            }
        }
        // una visita al completo, per vedere anche lo stato "completa"
        piano.stream()
                .filter(v -> v.prenotabile(oggi))
                .filter(v -> fruitori.stream().filter(f -> v.iscrizioneDi(f).isEmpty()).count() * max >= v.postiLiberi())
                .min(Comparator.comparingInt(Visita::postiLiberi))
                .ifPresent(v -> riempi(v, fruitori, max));
    }

    private void riempi(Visita visita, List<Fruitore> fruitori, int max) {
        for (Fruitore fruitore : fruitori) {
            if (visita.postiLiberi() > 0 && visita.iscrizioneDi(fruitore).isEmpty()) {
                servizi.iscrizioni().iscrivi(fruitore, visita, Math.min(max, visita.postiLiberi()));
            }
        }
    }
}
