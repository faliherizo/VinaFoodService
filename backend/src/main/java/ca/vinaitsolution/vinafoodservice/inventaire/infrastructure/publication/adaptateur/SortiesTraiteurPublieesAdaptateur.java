package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.port.SortiesTraiteurPubliees;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.OrigineMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.TypeOrigine;
import org.springframework.jdbc.core.simple.JdbcClient;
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

    static final String VALEUR = "SELECT COALESCE(-sum(valeur), 0) FROM inventaire.mouvement WHERE locataire_id = :locataire "
            + "AND site_id = :site AND origine_type = :type AND origine_id IN (:origines)";

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    public SortiesTraiteurPublieesAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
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
        BigDecimal valeur = jdbc.sql(VALEUR).param("locataire", locataire.valeur()).param("site", service.site())
                .param("type", TypeOrigine.TRAITEUR.name()).param("origines", origines).query(BigDecimal.class).single();
        return valeur.max(BigDecimal.ZERO);
    }
}
