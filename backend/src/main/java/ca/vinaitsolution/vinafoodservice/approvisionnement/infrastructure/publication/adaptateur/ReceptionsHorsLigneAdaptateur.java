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
 * Réceptions en cours d'un site lues sous la RLS du tenant (deux requêtes HQL paramétrées, ADR 0189), chacune avec ce que l'avis de livraison le plus
 * récent de sa commande annonce par article (port publié du module integration, VF-55) ; le constat rejoué passe par la commande du
 * module, qui applique la portée, la validation et le verrou optimiste.
 */
@Component
public class ReceptionsHorsLigneAdaptateur implements ReceptionsHorsLigne {

    static final String RECEPTIONS = """
            select c.id, c.numero, r.bonLivraison, r.livreeLe, r.version
            from ReceptionJpa r join CommandeJpa c on c.locataireId = r.locataireId and c.id = r.commandeId
            where r.locataireId = :locataire and c.siteId = :site and r.etat = 'EN_COURS' order by r.commenceeLe, c.id
            """;
    /**
     * Dernier constat de chaque article de la réception en cours par sous-requête corrélée, au lieu d'une jointure latérale (ADR 0189).
     * Une réception suivante (VF-91) n'attend que son reliquat, à la quantité figée à son commencement.
     */
    static final String ARTICLES = """
            select l.commandeId, l.denreeId, l.denreeNom, l.format, coalesce(a.quantite, l.commandee), k.quantiteLivree, l.codeProduit
            from LigneCommandeJpa l join ReceptionJpa r on r.locataireId = l.locataireId and r.commandeId = l.commandeId
              and r.etat = 'EN_COURS'
            left join ArticleAttenduJpa a on a.locataireId = r.locataireId and a.receptionId = r.id and a.denreeId = l.denreeId
            left join ConstatReceptionJpa k on k.locataireId = r.locataireId and k.receptionId = r.id and k.denreeId = l.denreeId
              and k.rang = (select max(d.rang) from ConstatReceptionJpa d
                where d.locataireId = r.locataireId and d.receptionId = r.id and d.denreeId = l.denreeId)
            where l.locataireId = :locataire and l.commandeId in (:commandes) and l.commandee > 0
              and (r.rang = 1 or a.denreeId is not null)
            order by l.denreeNom, l.denreeId
            """;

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
        List<Object[]> receptions = entites.createQuery(RECEPTIONS, Object[].class).setParameter("locataire", locataire.valeur())
                .setParameter("site", site.get()).setMaxResults(RECEPTIONS_MAX).getResultList();
        if (receptions.isEmpty()) {
            return List.of();
        }
        Map<UUID, List<ReceptionHorsLigneVue.ArticleHorsLigne>> articles = articles(locataire, receptions);
        return receptions.stream().map(ligne -> reception(ligne, articles)).toList();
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

    private Map<UUID, List<ReceptionHorsLigneVue.ArticleHorsLigne>> articles(LocataireId locataire, List<Object[]> receptions) {
        List<UUID> commandes = receptions.stream().map(ligne -> (UUID) ligne[0]).toList();
        Map<UUID, Optional<AvisDetailVue>> annonces = commandes.stream().collect(Collectors.toMap(commande -> commande,
                commande -> avis.dernierPourCommande(locataire, new CommandeAviseeVue(commande))));
        List<Object[]> lignes = entites.createQuery(ARTICLES, Object[].class).setParameter("locataire", locataire.valeur())
                .setParameter("commandes", commandes).getResultList();
        return lignes.stream().collect(Collectors.groupingBy(colonnes -> (UUID) colonnes[0],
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
