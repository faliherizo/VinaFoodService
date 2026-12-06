package ca.vinaitsolution.vinafoodservice.integration.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.EnvoiNonRelancable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.politique.PolitiqueResilience;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Suivi d'un envoi de la boîte d'envoi comptable (VF-27, ADR 0161) : état, essais faits, prochain essai, dernier code d'échec,
 * programmation et accusé. Mêmes règles que l'envoi des bons (ADR 0157) : reprise à délai croissant, abandon visible et relançable.
 */
public record SuiviEnvoi(EtatEnvoi etat, int essais, Optional<Instant> prochainEssai, Optional<String> dernierCode, Instant programmeLe,
                         Optional<Instant> envoyeLe) {

    public SuiviEnvoi {
        Objects.requireNonNull(etat, "etat");
        Objects.requireNonNull(prochainEssai, "prochainEssai");
        Objects.requireNonNull(dernierCode, "dernierCode");
        Objects.requireNonNull(programmeLe, "programmeLe");
        Objects.requireNonNull(envoyeLe, "envoyeLe");
        if (essais < 0) {
            throw new IllegalArgumentException("Essais négatifs");
        }
    }

    /** Programmé pour un premier essai immédiat. */
    public static SuiviEnvoi programme(Instant le) {
        return new SuiviEnvoi(EtatEnvoi.EN_ATTENTE, 0, Optional.of(le), Optional.empty(), le, Optional.empty());
    }

    public boolean estDu(Instant maintenant) {
        return etat == EtatEnvoi.EN_ATTENTE && prochainEssai.filter(essai -> !essai.isAfter(maintenant)).isPresent();
    }

    public SuiviEnvoi reussi(Instant le) {
        return new SuiviEnvoi(EtatEnvoi.ENVOYE, Math.addExact(essais, 1), Optional.empty(), dernierCode, programmeLe, Optional.of(le));
    }

    /** Essai échoué : reprise selon la politique, ou abandon quand les essais sont épuisés. */
    public SuiviEnvoi echoue(String code, Instant le, PolitiqueResilience politique) {
        int faits = Math.addExact(essais, 1);
        Optional<Instant> prochain = politique.prochainEssai(faits, le);
        return new SuiviEnvoi(prochain.isPresent() ? EtatEnvoi.EN_ATTENTE : EtatEnvoi.ABANDONNE, faits, prochain, Optional.of(code),
                programmeLe, Optional.empty());
    }

    /** Remis à plus tard sans être compté (disjoncteur ouvert jusqu'à cet instant). */
    public SuiviEnvoi differe(Instant jusqua) {
        return new SuiviEnvoi(etat, essais, Optional.of(jusqua), dernierCode, programmeLe, envoyeLe);
    }

    /** Nouveau cycle d'essais d'un envoi abandonné. @throws EnvoiNonRelancable s'il n'est pas abandonné */
    public SuiviEnvoi relance(Instant le) {
        if (etat != EtatEnvoi.ABANDONNE) {
            throw new EnvoiNonRelancable();
        }
        return new SuiviEnvoi(EtatEnvoi.EN_ATTENTE, 0, Optional.of(le), dernierCode, programmeLe, Optional.empty());
    }
}
