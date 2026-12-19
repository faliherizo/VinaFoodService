package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.approvisionnement.adaptateur;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.ArticlesRecusPublies;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.ArticleRecuPublieVue;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresJoursSites;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.ArticlesRecusPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.ArticleRecuPilotageVue;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Articles reçus de plusieurs sites, lus en une fois par le port publié de l'approvisionnement (VF-39). */
@Component
public class ArticlesRecusPilotageAdaptateur implements ArticlesRecusPilotage {

    private final ArticlesRecusPublies articles;

    public ArticlesRecusPilotageAdaptateur(ArticlesRecusPublies articles) {
        this.articles = articles;
    }

    @Override
    @LectureComposeeBornee(borne = "≤ 200 sites, ≤ 31 jours ; ≤ 60 000 articles reçus")
    public Map<UUID, List<ArticleRecuPilotageVue>> articles(LocataireId locataire, CriteresJoursSites criteres) {
        Map<UUID, List<ArticleRecuPilotageVue>> parSite = new LinkedHashMap<>();
        articles.articles(locataire, new ArticlesRecusPublies.Demande(criteres.sites(), criteres.du(), criteres.au()))
                .forEach((site, lus) -> parSite.put(site, lus.stream().map(ArticlesRecusPilotageAdaptateur::article).toList()));
        return parSite;
    }

    static ArticleRecuPilotageVue article(ArticleRecuPublieVue lu) {
        return new ArticleRecuPilotageVue(new ArticleRecuPilotageVue.Commande(lu.commande().id(), lu.commande().numero(),
                lu.commande().livreeLe()), lu.denree().id(), lu.denree().nom(),
                new ArticleRecuPilotageVue.Quantites(lu.quantites().commandee(), lu.quantites().livree()),
                new ArticleRecuPilotageVue.Prix(lu.prix().convenu(), lu.prix().recu(), lu.prix().estSubstitue()));
    }
}
