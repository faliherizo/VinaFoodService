package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.ConstaterArticleCommande;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.gestionnaire.ConstaterArticleGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.ReceptionsHorsLigne;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.service.AnnoncesAvis;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.ReceptionHorsLigneVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.MotifRetourId;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.integration.application.port.AvisLivraisonPublies;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.AvisDetailVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.CommandeAviseeVue;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Réceptions en cours d'un site lues sous la RLS du tenant (deux requêtes paramétrées), chacune avec ce que l'avis de livraison le plus
 * récent de sa commande annonce par article (port publié du module integration, VF-55) ; le constat rejoué passe par la commande du
 * module, qui applique la portée, la validation et le verrou optimiste.
 */
@Component
public class ReceptionsHorsLigneAdaptateur implements ReceptionsHorsLigne {

    static final String RECEPTIONS = "SELECT c.id, c.numero, r.bon_livraison, r.livree_le, r.version FROM approvisionnement.reception r "
            + "JOIN approvisionnement.commande c ON c.locataire_id = r.locataire_id AND c.id = r.commande_id "
            + "WHERE r.locataire_id = :locataire AND c.site_id = :site AND r.etat = 'EN_COURS' ORDER BY r.commencee_le, c.id "
            + "LIMIT :limite";
    static final String ARTICLES = "SELECT l.commande_id, l.denree_id, l.denree_nom, l.format, l.commandee, d.quantite_livree, "
            + "l.code_produit "
            + "FROM approvisionnement.ligne_commande l JOIN approvisionnement.reception r ON r.locataire_id = l.locataire_id "
            + "AND r.commande_id = l.commande_id LEFT JOIN LATERAL (SELECT k.quantite_livree FROM approvisionnement.constat_reception k "
            + "WHERE k.locataire_id = r.locataire_id AND k.reception_id = r.id AND k.denree_id = l.denree_id ORDER BY k.rang DESC LIMIT 1) d "
            + "ON true WHERE l.locataire_id = :locataire AND l.commande_id IN (:commandes) AND l.commandee > 0 "
            + "ORDER BY l.denree_nom, l.denree_id";

    private final EntityManager entites;
    private final PorteeLocataire portee;
    private final ConstaterArticleGestionnaire constats;
    private final AvisLivraisonPublies avis;

    public ReceptionsHorsLigneAdaptateur(EntityManager entites, PorteeLocataire portee, ConstaterArticleGestionnaire constats,
                                         AvisLivraisonPublies avis) {
        this.entites = entites;
        this.portee = portee;
        this.constats = constats;
        this.avis = avis;
    }

    @Override
    @Transactional(readOnly = true)
    @LectureComposeeBornee(borne = "≤ 50 réceptions en cours d'un site ; leurs articles (≤ 1 par denrée commandée) ; "
            + "l'avis le plus récent de chacune")
    public List<ReceptionHorsLigneVue> enCours(LocataireId locataire, String siteId) {
        Optional<UUID> site = identifiant(siteId);
        if (site.isEmpty()) {
            return List.of();
        }
        portee.appliquer(locataire);
        List<?> receptions = entites.createNativeQuery(RECEPTIONS).setParameter("locataire", locataire.valeur())
                .setParameter("site", site.get()).setParameter("limite", RECEPTIONS_MAX).getResultList();
        if (receptions.isEmpty()) {
            return List.of();
        }
        Map<UUID, List<ReceptionHorsLigneVue.ArticleHorsLigne>> articles = articles(locataire, receptions);
        return receptions.stream().map(ligne -> reception((Object[]) ligne, articles)).toList();
    }

    @Override
    public long constater(LocataireId locataire, Constat constat, Acteur auteur) {
        ConstaterArticleCommande.Article article = new ConstaterArticleCommande.Article(locataire, new CommandeId(constat.commandeId()),
                new DenreeId(constat.denreeId()));
        Saisie saisie = constat.saisie();
        ConstaterArticleCommande.Qualite qualite = new ConstaterArticleCommande.Qualite(saisie.estConforme(),
                saisie.retour().motifId().map(MotifRetourId::new), saisie.retour().quantite());
        return constats.traiter(new ConstaterArticleCommande(article, new ConstaterArticleCommande.Saisie(saisie.livree(), qualite,
                Optional.empty(), new ConstaterArticleCommande.Tracabilite(saisie.peremption(), saisie.lot())), new VersionAgregat(constat.versionLue()), auteur)).version();
    }

    private Map<UUID, List<ReceptionHorsLigneVue.ArticleHorsLigne>> articles(LocataireId locataire, List<?> receptions) {
        List<UUID> commandes = receptions.stream().map(ligne -> (UUID) ((Object[]) ligne)[0]).toList();
        Map<UUID, Optional<AvisDetailVue>> annonces = commandes.stream().collect(Collectors.toMap(commande -> commande,
                commande -> avis.dernierPourCommande(locataire, new CommandeAviseeVue(commande))));
        List<?> lignes = entites.createNativeQuery(ARTICLES).setParameter("locataire", locataire.valeur())
                .setParameter("commandes", commandes).getResultList();
        return lignes.stream().map(ligne -> (Object[]) ligne).collect(Collectors.groupingBy(colonnes -> (UUID) colonnes[0],
                Collectors.mapping(colonnes -> article(colonnes, annonces.get((UUID) colonnes[0])), Collectors.toList())));
    }

    private static ReceptionHorsLigneVue.ArticleHorsLigne article(Object[] colonnes, Optional<AvisDetailVue> avis) {
        String codeProduit = (String) colonnes[6];
        return new ReceptionHorsLigneVue.ArticleHorsLigne((UUID) colonnes[1], (String) colonnes[2], (String) colonnes[3],
                (BigDecimal) colonnes[4], Optional.ofNullable((BigDecimal) colonnes[5]),
                avis.flatMap(annonce -> AnnoncesAvis.pour(annonce, codeProduit)));
    }

    private static ReceptionHorsLigneVue reception(Object[] colonnes, Map<UUID, List<ReceptionHorsLigneVue.ArticleHorsLigne>> articles) {
        UUID commande = (UUID) colonnes[0];
        return new ReceptionHorsLigneVue(commande, (String) colonnes[1], new ReceptionHorsLigneVue.Bon((String) colonnes[2],
                (LocalDate) colonnes[3]), ((Number) colonnes[4]).longValue(), articles.getOrDefault(commande, List.of()));
    }

    private static Optional<UUID> identifiant(String texte) {
        try {
            return Optional.of(UUID.fromString(texte));
        } catch (IllegalArgumentException mauvais) {
            return Optional.empty();
        }
    }
}
