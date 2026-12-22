package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.port.SortiesTraiteurPubliees;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.OrigineMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.TypeOrigine;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

/**
 * Valeur des sorties d'une demande de traiteur, lue du journal des mouvements sous la RLS du tenant (ADR 0123, 0176) : somme, au
 * signe inversé, des valeurs des mouvements dont l'origine dérive de la demande et d'un rang de sa proposition. Appelée dans la
 * transaction du service, elle voit les sorties qui viennent d'y être écrites.
 */
@Component
public class SortiesTraiteurPublieesAdaptateur implements SortiesTraiteurPubliees {

    static final String VALEUR = """
            select sum(m.valeur) from MouvementJpa m
            where m.locataireId = :locataire and m.siteId = :site and m.origineType = :type and m.origineId in (:origines)""";

    private final EntityManager entites;
    private final PorteeLocataire portee;

    public SortiesTraiteurPublieesAdaptateur(EntityManager entites, PorteeLocataire portee) {
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public BigDecimal valeur(LocataireId locataire, ServiceServi service) {
        if (service.articles() > ARTICLES_MAX) {
            throw new IllegalArgumentException("au plus " + ARTICLES_MAX + " articles par service de traiteur");
        }
        if (service.articles() <= 0) {
            return BigDecimal.ZERO;
        }
        portee.appliquer(locataire);
        List<UUID> origines = IntStream.range(0, service.articles())
                .mapToObj(rang -> OrigineMouvement.traiteur(service.demande(), rang).id()).toList();
        BigDecimal sortie = entites.createQuery(VALEUR, BigDecimal.class).setParameter("locataire", locataire.valeur())
                .setParameter("site", service.site()).setParameter("type", TypeOrigine.TRAITEUR.name()).setParameter("origines", origines)
                .getSingleResult();
        return sortie == null ? BigDecimal.ZERO : sortie.negate().max(BigDecimal.ZERO);
    }
}
