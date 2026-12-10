package it.unibs.ingsw.visite.model;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Objects;

/**
 * Stato del ciclo mensile (value object immutabile: ogni avanzamento produce un nuovo ciclo).
 * <pre>
 *  RACCOLTA_DISPONIBILITA ──▶ GENERAZIONE_PIANO ──▶ MODIFICA_CORPO_DATI ──▶ RACCOLTA_ISCRIZIONI ─┐
 *        ▲   (il mese di riferimento avanza di uno)                                            │
 *        └──────────────────────────────────────────────────────────────────────────────────────┘
 * </pre>
 * Con mese di riferimento i: il piano riguarda il mese i+1, le disponibilità il mese i+2,
 * le date precluse il mese i+3.
 */
public record CicloMensile(YearMonth meseRiferimento, FaseCiclo fase) {

    /** Il nuovo mese "inizia" il giorno 16: dal 16 in poi il mese di riferimento è il successivo. */
    public static final int GIORNO_CAMBIO_MESE = 16;

    public CicloMensile {
        Objects.requireNonNull(meseRiferimento, "meseRiferimento");
        Objects.requireNonNull(fase, "fase");
    }

    /** Ciclo di un sistema appena configurato: si parte raccogliendo le disponibilità. */
    public static CicloMensile iniziale(LocalDate oggi) {
        return new CicloMensile(meseRiferimentoPer(oggi), FaseCiclo.RACCOLTA_DISPONIBILITA);
    }

    public static YearMonth meseRiferimentoPer(LocalDate oggi) {
        YearMonth corrente = YearMonth.from(oggi);
        return oggi.getDayOfMonth() < GIORNO_CAMBIO_MESE ? corrente : corrente.plusMonths(1);
    }

    /** Mese del piano delle visite (i+1). */
    public YearMonth mesePiano() {
        return meseRiferimento.plusMonths(1);
    }

    /** Mese per cui i volontari dichiarano le disponibilità (i+2). */
    public YearMonth meseDisponibilita() {
        return meseRiferimento.plusMonths(2);
    }

    /** Mese in cui il configuratore può indicare le date precluse (i+3). */
    public YearMonth meseDatePrecluse() {
        return meseRiferimento.plusMonths(3);
    }

    /** @throws EccezioneDominio se il ciclo non si trova nella fase richiesta */
    public void richiediFase(FaseCiclo attesa) {
        if (fase != attesa) {
            throw new EccezioneDominio("err.ciclo.fase_errata", attesa, fase);
        }
    }

    /** @return il ciclo nella fase successiva; chiudendo la raccolta disponibilità avanza anche il mese */
    public CicloMensile avanza() {
        YearMonth mese = fase == FaseCiclo.RACCOLTA_DISPONIBILITA ? meseRiferimento.plusMonths(1) : meseRiferimento;
        return new CicloMensile(mese, fase.successiva());
    }
}
