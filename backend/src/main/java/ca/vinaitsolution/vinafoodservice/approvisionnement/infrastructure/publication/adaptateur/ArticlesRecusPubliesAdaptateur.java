package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.ArticlesRecusPublies;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.ArticleRecuPublieVue;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Implémente le port publié : une requête HQL au texte fixe et paramétrée (ADR 0189) joint la réception attestée, sa commande, ses
 * lignes et la somme de leurs constats ; la RLS isole le tenant, la requête le filtre aussi. La présence d'une substitution se compte
 * ({@code count} d'une colonne ignore ses valeurs nulles) au lieu de {@code bool_or}, propre à PostgreSQL.
 */
@Component
public class ArticlesRecusPubliesAdaptateur implements ArticlesRecusPublies {

    static final String ARTICLES = """
            select c.siteId, c.id, c.numero, r.livreeLe, l.denreeId, l.denreeNom, l.commandee, l.prix,
              sum(k.quantiteLivree), count(k.substitution), max(k.prixSubstitution)
            from ReceptionJpa r join CommandeJpa c on c.locataireId = r.locataireId and c.id = r.commandeId
            join LigneCommandeJpa l on l.locataireId = c.locataireId and l.commandeId = c.id
            join ConstatReceptionJpa k on k.locataireId = r.locataireId and k.receptionId = r.id and k.denreeId = l.denreeId
            where r.locataireId = :locataire and r.etat = 'ATTESTEE' and c.siteId in (:sites) and r.livreeLe between :du and :au
            group by c.siteId, c.id, c.numero, r.livreeLe, l.denreeId, l.denreeNom, l.commandee, l.prix
            order by c.siteId, r.livreeLe, c.numero, l.denreeId
            """;

    private final EntityManager entites;
    private final PorteeLocataire portee;

    public ArticlesRecusPubliesAdaptateur(EntityManager entites, PorteeLocataire portee) {
        this.entites = entites;
        this.portee = portee;
    }

    /** Article lu et son site. */
    private record Lu(UUID site, ArticleRecuPublieVue article) {
    }

    @Override
    @Transactional(readOnly = true)
    @LectureComposeeBornee(borne = "≤ 200 sites, ≤ 31 jours ; ≤ 60 000 articles reçus")
    public Map<UUID, List<ArticleRecuPublieVue>> articles(LocataireId locataire, Demande demande) {
        if (demande.sites().isEmpty()) {
            return Map.of();
        }
        portee.appliquer(locataire);
        List<Lu> lus = entites.createQuery(ARTICLES, Object[].class).setParameter("locataire", locataire.valeur())
                .setParameter("sites", List.copyOf(demande.sites())).setParameter("du", demande.du()).setParameter("au", demande.au())
                .setMaxResults(ARTICLES_MAX + 1).getResultList().stream().map(ArticlesRecusPubliesAdaptateur::lu).toList();
        if (lus.size() > ARTICLES_MAX) {
            throw new IllegalArgumentException("au plus " + ARTICLES_MAX + " articles reçus par lecture");
        }
        return lus.stream().collect(Collectors.groupingBy(Lu::site, LinkedHashMap::new, Collectors.mapping(Lu::article,
                Collectors.toList())));
    }

    private static Lu lu(Object[] colonnes) {
        return new Lu((UUID) colonnes[0], new ArticleRecuPublieVue(
                new ArticleRecuPublieVue.Commande((UUID) colonnes[1], (String) colonnes[2], (LocalDate) colonnes[3]),
                new ArticleRecuPublieVue.Denree((UUID) colonnes[4], (String) colonnes[5]),
                new ArticleRecuPublieVue.Quantites((BigDecimal) colonnes[6], (BigDecimal) colonnes[8]),
                new ArticleRecuPublieVue.Prix((BigDecimal) colonnes[7], Optional.ofNullable((BigDecimal) colonnes[10]),
                        ((Number) colonnes[9]).longValue() > 0)));
    }
}
