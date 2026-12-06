package ca.vinaitsolution.vinafoodservice.prevision.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.PresencesReellesPubliees;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.PresenceReellePublieeVue;
import ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.depot.PresenceReelleDepot;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Implémente le port publié des présences réelles (VF-31) : une lecture bornée du dépôt pour tous les sites demandés (VF-34b), réduite
 * au jour, au repas et au nombre, regroupée par site.
 */
@Component
public class PresencesReellesPublieesAdaptateur implements PresencesReellesPubliees {

    private final PresenceReelleDepot depot;
    private final PorteeLocataire portee;

    public PresencesReellesPublieesAdaptateur(PresenceReelleDepot depot, PorteeLocataire portee) {
        this.depot = depot;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    @LectureComposeeBornee(borne = "≤ 200 sites ; par site, ≤ 121 jours et 25 000 présences au plus")
    public Map<String, List<PresenceReellePublieeVue>> presencesReelles(LocataireId locataire, Set<String> sites, LocalDate du,
                                                                        LocalDate au) {
        List<UUID> identifiants = sites.stream().flatMap(site -> site(site).stream()).toList();
        if (identifiants.isEmpty() || au.isBefore(du) || ChronoUnit.DAYS.between(du, au) >= JOURS_MAXIMUM) {
            return Map.of();
        }
        portee.appliquer(locataire);
        Map<String, List<PresenceReellePublieeVue>> parSite = depot.desSites(locataire.valeur(),
                        new PresenceReelleDepot.FenetreSites(identifiants, du, au), Limit.of(PRESENCES_MAX * identifiants.size() + 1))
                .stream().collect(Collectors.groupingBy(presence -> presence.cle().siteId().toString(), LinkedHashMap::new,
                        Collectors.mapping(presence -> new PresenceReellePublieeVue(presence.cle().jour(), presence.cle().typeRepasId(),
                                presence.saisie().nombre()), Collectors.toList())));
        if (parSite.values().stream().anyMatch(presences -> presences.size() > PRESENCES_MAX)) {
            throw new IllegalArgumentException("au plus " + PRESENCES_MAX + " présences par site et par lecture");
        }
        return parSite;
    }

    /** Un identifiant absent ou mal formé ne désigne aucun site (contrat du port) : ignoré, jamais une exception. */
    private static Optional<UUID> site(String texte) {
        if (texte == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(UUID.fromString(texte));
        } catch (IllegalArgumentException malForme) {
            return Optional.empty();
        }
    }
}
