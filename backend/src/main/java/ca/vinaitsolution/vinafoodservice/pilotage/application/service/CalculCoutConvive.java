package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresJoursSites;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresSaisiesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.PresencesConvivesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.ValorisationInventairePilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.PresencesConvivesPilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Periode;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.ValeurPeriode;

import java.math.BigDecimal;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Faits du coût par convive (VF-51, ADR 0179) : par site et par période, valeur des denrées consommées (sorties de production et
 * pertes de l'inventaire, au coût moyen pondéré) et présences — réelles, prévues à défaut pour les jours sans présence réelle —, du
 * premier jour de la période à son jour de référence, sur les jours de la tranche lue (VF-98). Le coût par convive est leur quotient ;
 * un site dont des jours sont prévus est marqué estimé et ces jours sont comptés dans les facteurs publiés (ADR 0104).
 */
public record CalculCoutConvive(Sources sources, BornesJournee journees) implements CalculFaits {

    /** Valorisation de l'inventaire et présences de la prévision. */
    public record Sources(ValorisationInventairePilotage valorisation, PresencesConvivesPilotage presences) {

        public Sources {
            Objects.requireNonNull(valorisation, "valorisation");
            Objects.requireNonNull(presences, "presences");
        }
    }

    public CalculCoutConvive {
        Objects.requireNonNull(sources, "sources");
        Objects.requireNonNull(journees, "journees");
    }

    /** Faits d'une période et jours prévus. */
    private record Lus(List<FaitRapport> faits, int joursPrevus) {
    }

    @Override
    public CalculRapport.Faits lire(LocataireId locataire, LectureTranche lecture) {
        Lus lus = lecture.joursJusquALaReference().filter(jours -> !lecture.sites().isEmpty())
                .map(jours -> lire(locataire, lecture.sites(), jours, lecture.enB())).orElseGet(() -> new Lus(List.of(), 0));
        return new CalculRapport.Faits(lus.faits(), 0, lus.joursPrevus());
    }

    private Lus lire(LocataireId locataire, Set<UUID> sites, Periode jours, boolean enB) {
        Map<UUID, BigDecimal> consommees = sources.valorisation().consommations(locataire, new CriteresSaisiesPilotage(sites,
                journees.debutDu(jours.debut()), journees.finDu(jours.fin())));
        Map<UUID, PresencesConvivesPilotageVue> presences = sources.presences().presences(locataire,
                new CriteresJoursSites(sites, jours.debut(), jours.fin()));
        Set<UUID> lus = new LinkedHashSet<>(consommees.keySet());
        lus.addAll(presences.keySet());
        List<FaitRapport> faits = lus.stream().map(site -> fait(site, consommees.getOrDefault(site, BigDecimal.ZERO),
                Optional.ofNullable(presences.get(site)), enB)).toList();
        return new Lus(faits, presences.values().stream().mapToInt(PresencesConvivesPilotageVue::joursPrevus).sum());
    }

    private static FaitRapport fait(UUID site, BigDecimal consommee, Optional<PresencesConvivesPilotageVue> presences, boolean enB) {
        ValeurPeriode valeur = new ValeurPeriode(consommee, presences.map(PresencesConvivesPilotageVue::total).orElse(BigDecimal.ZERO),
                presences.map(PresencesConvivesPilotageVue::estEstimee).orElse(false));
        return new FaitRapport(new FaitRapport.Origine(site, Optional.empty(), site), "", valeur.contribution(enB));
    }
}
