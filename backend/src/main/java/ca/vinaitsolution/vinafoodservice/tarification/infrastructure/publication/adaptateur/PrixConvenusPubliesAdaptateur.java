package ca.vinaitsolution.vinafoodservice.tarification.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.PrixConvenusPublies;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.PrixConvenuPublieVue;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Prix convenus publiés : une requête native paramétrée, sous la RLS du tenant, qui retient pour chaque article le contrat du
 * fournisseur desservant le site au jour dont le début est le plus récent (puis le numéro).
 */
@Component
public class PrixConvenusPubliesAdaptateur implements PrixConvenusPublies {

    static final String PRIX_CONVENUS = "SELECT DISTINCT ON (p.article_id) p.article_id, p.prix, p.tolerance, c.id, c.numero "
            + "FROM tarification.prix_convenu p JOIN tarification.contrat c ON c.locataire_id = p.locataire_id AND c.id = p.contrat_id "
            + "JOIN tarification.site_contrat s ON s.locataire_id = c.locataire_id AND s.contrat_id = c.id "
            + "WHERE p.locataire_id = :locataire AND c.fournisseur_id = :fournisseur AND s.site_id = :site "
            + "AND c.debut <= :jour AND c.fin >= :jour AND p.article_id IN (:articles) "
            + "ORDER BY p.article_id, c.debut DESC, c.numero";

    private final EntityManager entites;
    private final PorteeLocataire portee;

    public PrixConvenusPubliesAdaptateur(EntityManager entites, PorteeLocataire portee) {
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Map<UUID, PrixConvenuPublieVue> prixConvenus(LocataireId locataire, Achat achat, Set<UUID> articles) {
        if (articles.size() > ARTICLES_MAX) {
            throw new IllegalArgumentException("au plus " + ARTICLES_MAX + " articles par lecture des prix convenus");
        }
        if (articles.isEmpty()) {
            return Map.of();
        }
        portee.appliquer(locataire);
        List<?> lignes = entites.createNativeQuery(PRIX_CONVENUS).setParameter("locataire", locataire.valeur())
                .setParameter("fournisseur", achat.fournisseur()).setParameter("site", achat.site()).setParameter("jour", achat.jour())
                .setParameter("articles", List.copyOf(articles)).getResultList();
        return lignes.stream().map(PrixConvenusPubliesAdaptateur::prix)
                .collect(Collectors.toMap(PrixConvenuPublieVue::article, Function.identity()));
    }

    private static PrixConvenuPublieVue prix(Object ligne) {
        Object[] colonnes = (Object[]) ligne;
        return new PrixConvenuPublieVue((UUID) colonnes[0], (BigDecimal) colonnes[1], (BigDecimal) colonnes[2], (UUID) colonnes[3],
                (String) colonnes[4]);
    }
}
