package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresJoursSites;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.ArticlesRecusPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.ArticleRecuPilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.politique.PolitiqueGraviteAnomalies;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Anomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.NatureObjetAnomalie;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Contrôle des articles reçus (EF-63, VF-39) : les articles des réceptions attestées livrées dans les jours examinés, lus en une fois
 * pour tous les sites ; chaque contrôle (quantité, prix) dit quel écart d'un article est une anomalie. La donnée visée est l'article
 * de la commande (« commande|denrée »), nommé par sa denrée.
 */
public abstract class DetecteurArticlesRecus implements DetecteurAnomalies {

    /** Lecture de l'approvisionnement. */
    static final String LECTURE_APPROVISIONNEMENT = "approvisionnement.lire";

    private final ArticlesRecusPilotage articles;

    protected DetecteurArticlesRecus(ArticlesRecusPilotage articles) {
        this.articles = Objects.requireNonNull(articles, "articles");
    }

    @Override
    public Set<String> permissions() {
        return Set.of(LECTURE_APPROVISIONNEMENT);
    }

    /** Écart de l'article en pourcentage, s'il fait une anomalie à cette tolérance ; vide sinon. */
    protected abstract Optional<BigDecimal> ecart(ArticleRecuPilotageVue article, int tolerance);

    /** Facteurs propres au contrôle, après la commande et la denrée. */
    protected abstract void facteurs(ArticleRecuPilotageVue article, FacteursAnomalie facteurs);

    @Override
    public List<Anomalie> detecter(ContexteDetection contexte) {
        Map<UUID, List<ArticleRecuPilotageVue>> lus = articles.articles(contexte.locataire(), new CriteresJoursSites(
                contexte.identifiants(), contexte.fenetre().depuis(), contexte.fenetre().aujourdhui()));
        int tolerance = contexte.reglage().seuil();
        return contexte.sites().stream().flatMap(site -> lus.getOrDefault(site.id(), List.of()).stream()
                .flatMap(article -> ecart(article, tolerance).map(ecart -> anomalie(site.id(), article, ecart, tolerance)).stream()))
                .toList();
    }

    private Anomalie anomalie(UUID site, ArticleRecuPilotageVue article, BigDecimal ecart, int tolerance) {
        FacteursAnomalie facteurs = new FacteursAnomalie().texte("COMMANDE", article.commande().numero())
                .texte("DENREE", article.nomDenree());
        facteurs(article, facteurs);
        facteurs.nombre("ECART_POURCENTAGE", ecart).entier("TOLERANCE_POURCENTAGE", tolerance);
        return new Anomalie(new Anomalie.Constat(type(), PolitiqueGraviteAnomalies.depassement(ecart, tolerance), "reception"), site,
                new Anomalie.Objet(NatureObjetAnomalie.RECEPTION, article.cle(), article.nomDenree()), article.commande().livreeLe(),
                facteurs.liste(), NatureObjetAnomalie.RECEPTION.faussees());
    }
}
