package ca.vinaitsolution.vinafoodservice.production.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.production.application.port.RegistresLecture;
import ca.vinaitsolution.vinafoodservice.production.application.port.SurplusPublies;
import ca.vinaitsolution.vinafoodservice.production.application.vue.SurplusPublieVue;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.production.infrastructure.persistance.jpa.SurplusJpa;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Surplus publiés aux autres modules (VF-12) : lus par JPA ou par la projection du registre, RLS forcée. */
@Repository
public class SurplusPubliesAdaptateur implements SurplusPublies {

    private final EntityManager entites;
    private final PorteeLocataire portee;
    private final RegistresLecture registres;

    public SurplusPubliesAdaptateur(EntityManager entites, PorteeLocataire portee, RegistresLecture registres) {
        this.entites = entites;
        this.portee = portee;
        this.registres = registres;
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

    private static Optional<UUID> identifiant(String texte) {
        try {
            return Optional.of(UUID.fromString(texte));
        } catch (IllegalArgumentException malForme) {
            return Optional.empty();
        }
    }
}
