package ca.vinaitsolution.vinafoodservice.production.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.production.application.port.SurplusParMetsPublies;
import ca.vinaitsolution.vinafoodservice.production.application.vue.SurplusUtilisableVue;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Implémente le port publié : une requête JPQL paramétrée additionne les portions des surplus utilisables par mets, une ligne par
 * mets au plus ; la RLS isole le tenant, la requête le filtre aussi.
 */
@Component
public class SurplusParMetsPubliesAdaptateur implements SurplusParMetsPublies {

    static final String UTILISABLES = "SELECT s.recetteId, SUM(s.portions) FROM SurplusJpa s WHERE s.locataireId = :locataire "
            + "AND s.siteId = :site AND s.jour <= :jour AND s.utiliserAuPlusTard >= :jour AND s.recetteId IN :recettes "
            + "AND NOT (s.jour = :jour AND s.typeRepasId = :repas) GROUP BY s.recetteId ORDER BY s.recetteId";

    private final EntityManager entites;
    private final PorteeLocataire portee;

    public SurplusParMetsPubliesAdaptateur(EntityManager entites, PorteeLocataire portee) {
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public List<SurplusUtilisableVue> utilisables(LocataireId locataire, Demande demande) {
        portee.appliquer(locataire);
        return entites.createQuery(UTILISABLES, Object[].class).setParameter("locataire", locataire.valeur())
                .setParameter("site", demande.site()).setParameter("jour", demande.jour()).setParameter("repas", demande.typeRepas())
                .setParameter("recettes", demande.recettes()).getResultList().stream()
                .map(ligne -> new SurplusUtilisableVue((UUID) ligne[0], (BigDecimal) ligne[1])).toList();
    }
}
