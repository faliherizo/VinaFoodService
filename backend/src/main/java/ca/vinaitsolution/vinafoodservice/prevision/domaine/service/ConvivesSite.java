package ca.vinaitsolution.vinafoodservice.prevision.domaine.service;

import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.Cedule;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.ContingentId;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Convives d'un site sur des jours (VF-51, ADR 0179) : un jour où au moins une présence réelle est saisie compte ses présences
 * réelles ; un jour sans présence réelle compte ses présences prévues — l'effectif des contingents présents selon les cédules, pour
 * chaque repas offert —, et il est compté comme prévu.
 */
public final class ConvivesSite {

    private final PresencesSite cedules;
    private final Map<ContingentId, Integer> effectifs;
    private final int repasParJour;

    /** Décompte des présences : réelles, prévues, et jours prévus. */
    public record Decompte(long reelles, long prevues, int joursPrevus) {
    }

    /**
     * @param cedules      cédules du site
     * @param effectifs    effectif de chaque contingent ; une cédule d'un contingent inconnu ne compte pas
     * @param repasParJour repas offerts chaque jour (types de repas en vigueur)
     */
    public ConvivesSite(List<Cedule> cedules, Map<ContingentId, Integer> effectifs, int repasParJour) {
        if (repasParJour < 0) {
            throw new IllegalArgumentException("Un nombre de repas n'est jamais négatif");
        }
        this.cedules = new PresencesSite(cedules);
        this.effectifs = Map.copyOf(Objects.requireNonNull(effectifs, "effectifs"));
        this.repasParJour = repasParJour;
    }

    /** Du premier jour au dernier inclus, avec les présences réelles saisies de chaque jour. */
    public Decompte decompter(LocalDate du, LocalDate au, Map<LocalDate, Integer> reelles) {
        long saisies = 0;
        long prevues = 0;
        int joursPrevus = 0;
        for (LocalDate jour = du; !jour.isAfter(au); jour = jour.plusDays(1)) {
            Integer reel = reelles.get(jour);
            if (reel == null) {
                prevues += prevues(jour);
                joursPrevus++;
            } else {
                saisies += reel;
            }
        }
        return new Decompte(saisies, prevues, joursPrevus);
    }

    private long prevues(LocalDate jour) {
        return (long) repasParJour * cedules.presentes(jour).stream().mapToInt(cedule -> effectifs.getOrDefault(cedule.contingent(), 0))
                .sum();
    }
}
