package ca.vinaitsolution.vinafoodservice.production.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.production.application.port.PortionsServiesPubliees;
import ca.vinaitsolution.vinafoodservice.production.application.vue.PortionServieVue;
import ca.vinaitsolution.vinafoodservice.production.domaine.exception.LecturePortionsTropVaste;
import ca.vinaitsolution.vinafoodservice.production.infrastructure.persistance.jpa.ProductionJpa;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Implémente le port publié : les productions dont le service est saisi, lues par une requête JPQL paramétrée sous la borne plus une
 * ligne pour reconnaître un dépassement (ADR 0050) ; la RLS isole le tenant, la requête le filtre aussi.
 */
@Component
public class PortionsServiesPublieesAdaptateur implements PortionsServiesPubliees {

    static final String SERVIES = "SELECT p FROM ProductionJpa p WHERE p.locataireId = :locataire AND p.siteId = :site "
            + "AND p.jour BETWEEN :du AND :au AND p.servie IS NOT NULL";
    static final String AUX_REPAS = " AND p.typeRepasId IN :types";
    static final String ORDRE = " ORDER BY p.jour, p.typeRepasId, p.recetteId";
    static final String SERVIES_DES_SITES = "SELECT p FROM ProductionJpa p WHERE p.locataireId = :locataire AND p.siteId IN :sites "
            + "AND p.jour BETWEEN :du AND :au AND p.servie IS NOT NULL ORDER BY p.siteId, p.jour, p.typeRepasId, p.recetteId";

    private final EntityManager entites;
    private final PorteeLocataire portee;

    public PortionsServiesPublieesAdaptateur(EntityManager entites, PorteeLocataire portee) {
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public List<PortionServieVue> servies(LocataireId locataire, Demande demande) {
        portee.appliquer(locataire);
        boolean tousRepas = demande.typesRepas().isEmpty();
        TypedQuery<ProductionJpa> requete = entites.createQuery(SERVIES + (tousRepas ? "" : AUX_REPAS) + ORDRE, ProductionJpa.class)
                .setParameter("locataire", locataire.valeur()).setParameter("site", demande.site())
                .setParameter("du", demande.du()).setParameter("au", demande.au()).setMaxResults(LIGNES_MAX + 1);
        if (!tousRepas) {
            requete.setParameter("types", demande.typesRepas());
        }
        List<ProductionJpa> lignes = requete.getResultList();
        if (lignes.size() > LIGNES_MAX) {
            throw new LecturePortionsTropVaste();
        }
        return lignes.stream().map(PortionsServiesPublieesAdaptateur::vue).toList();
    }

    @Override
    @Transactional(readOnly = true)
    @LectureComposeeBornee(borne = "≤ 200 sites ; par site, ≤ 25 000 lignes de mets servis")
    public Map<UUID, List<PortionServieVue>> serviesDesSites(LocataireId locataire, DemandeSites demande) {
        if (demande.sites().isEmpty()) {
            return Map.of();
        }
        portee.appliquer(locataire);
        Map<UUID, List<PortionServieVue>> parSite = entites.createQuery(SERVIES_DES_SITES, ProductionJpa.class)
                .setParameter("locataire", locataire.valeur()).setParameter("sites", demande.sites())
                .setParameter("du", demande.du()).setParameter("au", demande.au())
                .setMaxResults(LIGNES_MAX * demande.sites().size() + 1).getResultList().stream()
                .collect(Collectors.groupingBy(ligne -> ligne.cle().siteId(), LinkedHashMap::new,
                        Collectors.mapping(PortionsServiesPublieesAdaptateur::vue, Collectors.toList())));
        if (parSite.values().stream().anyMatch(lignes -> lignes.size() > LIGNES_MAX)) {
            throw new LecturePortionsTropVaste();
        }
        return parSite;
    }

    private static PortionServieVue vue(ProductionJpa ligne) {
        ProductionJpa.Cle cle = ligne.cle();
        return new PortionServieVue(cle.jour(), cle.typeRepasId(), cle.recetteId(), ligne.contenu().servie());
    }
}
