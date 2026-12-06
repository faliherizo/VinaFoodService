package ca.vinaitsolution.vinafoodservice.production.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.production.application.port.RegistresLecture;
import ca.vinaitsolution.vinafoodservice.production.application.port.SurplusPublies;
import ca.vinaitsolution.vinafoodservice.production.application.vue.SurplusPublieVue;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.Quantite;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.production.infrastructure.persistance.depot.SurplusDepot;
import ca.vinaitsolution.vinafoodservice.production.infrastructure.persistance.jpa.SurplusJpa;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** Surplus publiés aux autres modules (VF-12) : lus par JPA ou par la projection du registre, RLS forcée. */
@Repository
public class SurplusPubliesAdaptateur implements SurplusPublies {

    private final EntityManager entites;
    private final PorteeLocataire portee;
    private final RegistresLecture registres;
    private final SurplusDepot depot;

    public SurplusPubliesAdaptateur(EntityManager entites, PorteeLocataire portee, RegistresLecture registres, SurplusDepot depot) {
        this.entites = entites;
        this.portee = portee;
        this.registres = registres;
        this.depot = depot;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<SurplusPublieVue> surplus(LocataireId locataire, String surplus) {
        portee.appliquer(locataire);
        return identifiant(surplus).flatMap(id -> Optional.ofNullable(entites.find(SurplusJpa.class, id)))
                .filter(ligne -> ligne.cle().locataireId().equals(locataire.valeur()))
                .map(ligne -> new SurplusPublieVue(ligne.cle().id(), ligne.cle().siteId(), ligne.contenu().nomMets(),
                        ligne.contenu().portions(), ligne.cle().jour(), ligne.contenu().utiliserAuPlusTard()));
    }

    @Override
    @Transactional(readOnly = true)
    @LectureComposeeBornee(borne = "au plus « maximum » surplus (≤ 100) d'un site à un jour")
    public List<SurplusPublieVue> utilisables(LocataireId locataire, String site, LocalDate jour, int maximum) {
        return identifiant(site).map(id -> registres.surplus(locataire, new SiteId(id), jour, new Pagination(1, maximum)).elements()
                .stream().map(vue -> new SurplusPublieVue(vue.id(), id, vue.mets().nom(), vue.mets().portions(), vue.repas().jour(),
                        vue.conservation().utiliserAuPlusTard())).toList()).orElse(List.of());
    }

    @Override
    @Transactional(readOnly = true)
    @LectureComposeeBornee(borne = "≤ 200 sites ; par site, au plus « maximum » surplus (≤ 100) à un jour")
    public Map<String, List<SurplusPublieVue>> utilisablesDesSites(LocataireId locataire, Set<String> sites, LocalDate jour, int maximum) {
        List<UUID> lus = sites.stream().flatMap(site -> identifiant(site).stream()).toList();
        if (lus.isEmpty()) {
            return Map.of();
        }
        portee.appliquer(locataire);
        return depot.utilisablesDesSites(locataire.valeur(), lus, jour, maximum).stream().collect(Collectors.groupingBy(
                ligne -> ligne.cle().siteId().toString(), LinkedHashMap::new, Collectors.mapping(ligne -> new SurplusPublieVue(
                        ligne.cle().id(), ligne.cle().siteId(), ligne.contenu().nomMets(), new Quantite(ligne.contenu().portions()).valeur(),
                        ligne.cle().jour(), ligne.contenu().utiliserAuPlusTard()), Collectors.toList())));
    }

    private static Optional<UUID> identifiant(String texte) {
        try {
            return Optional.of(UUID.fromString(texte));
        } catch (IllegalArgumentException malForme) {
            return Optional.empty();
        }
    }
}
