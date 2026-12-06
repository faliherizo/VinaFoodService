package ca.vinaitsolution.vinafoodservice.prevision.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.PresencesReellesPubliees;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.PresenceReellePublieeVue;
import ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.depot.PresenceReelleDepot;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Implémente le port publié des présences réelles (VF-31) : lecture bornée du dépôt, réduite au jour, au repas et au nombre. */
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
    @LectureComposeeBornee(borne = "≤ 121 jours d'un site, 25 000 présences au plus")
    public List<PresenceReellePublieeVue> presencesReelles(LocataireId locataire, String site, LocalDate du, LocalDate au) {
        Optional<UUID> identifiant = site(site);
        if (identifiant.isEmpty() || au.isBefore(du) || ChronoUnit.DAYS.between(du, au) >= JOURS_MAXIMUM) {
            return List.of();
        }
        portee.appliquer(locataire);
        return depot.findFirst25000ByLocataireIdAndSiteIdAndJourBetweenOrderByJourAsc(locataire.valeur(), identifiant.get(), du, au).stream()
                .map(presence -> new PresenceReellePublieeVue(presence.cle().jour(), presence.cle().typeRepasId(), presence.saisie().nombre()))
                .toList();
    }

    /** Un identifiant absent ou mal formé ne désigne aucun site (contrat du port) : vide, jamais une exception. */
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
