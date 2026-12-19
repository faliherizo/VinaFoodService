package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.pilotage.application.port.ArticlesRecusPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.ArticleRecuPilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.politique.PolitiqueDepassement;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAnomalie;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Prix reçu hors de l'intervalle (EF-63, VF-39) : un article livré à un prix (celui de sa substitution) qui s'écarte de plus de N %,
 * en plus ou en moins, du prix convenu à la commande — l'intervalle est la tolérance du tenant autour du prix convenu. Facteurs :
 * commande, denrée, prix convenu, prix reçu, écart, tolérance.
 */
public class DetecteurPrixRecusHorsIntervalle extends DetecteurArticlesRecus {

    public DetecteurPrixRecusHorsIntervalle(ArticlesRecusPilotage articles) {
        super(articles);
    }

    @Override
    public String code() {
        return "prix-recus-hors-intervalle";
    }

    @Override
    public TypeAnomalie type() {
        return TypeAnomalie.PRIX_RECU_HORS_INTERVALLE;
    }

    @Override
    protected Optional<BigDecimal> ecart(ArticleRecuPilotageVue article, int tolerance) {
        return article.prix().recu().flatMap(recu -> PolitiqueDepassement.ecartAbsolu(article.prix().convenu(), recu, tolerance));
    }

    @Override
    protected void facteurs(ArticleRecuPilotageVue article, FacteursAnomalie facteurs) {
        facteurs.nombre("PRIX_CONVENU", article.prix().convenu()).nombre("PRIX_RECU", article.prix().recu().orElseThrow());
    }
}
