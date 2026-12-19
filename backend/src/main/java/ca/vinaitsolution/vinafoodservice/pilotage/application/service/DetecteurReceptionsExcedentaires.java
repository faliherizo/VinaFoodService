package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.pilotage.application.port.ArticlesRecusPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.ArticleRecuPilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.politique.PolitiqueDepassement;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAnomalie;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Réception supérieure à la commande (EF-63, VF-39) : un article livré sans substitution en quantité supérieure de plus de N % à la
 * quantité commandée — la réception surévalue le stock et les coûts. Une substitution, qui peut changer le format, n'est pas
 * comparée. Facteurs : commande, denrée, commandée, livrée, écart, tolérance.
 */
public class DetecteurReceptionsExcedentaires extends DetecteurArticlesRecus {

    public DetecteurReceptionsExcedentaires(ArticlesRecusPilotage articles) {
        super(articles);
    }

    @Override
    public String code() {
        return "reception-superieure-commande";
    }

    @Override
    public TypeAnomalie type() {
        return TypeAnomalie.RECEPTION_SUPERIEURE_COMMANDE;
    }

    @Override
    protected Optional<BigDecimal> ecart(ArticleRecuPilotageVue article, int tolerance) {
        if (article.prix().estSubstitue()) {
            return Optional.empty();
        }
        return PolitiqueDepassement.ecart(article.quantites().commandee(), article.quantites().livree(), tolerance);
    }

    @Override
    protected void facteurs(ArticleRecuPilotageVue article, FacteursAnomalie facteurs) {
        facteurs.nombre("COMMANDEE", article.quantites().commandee()).nombre("LIVREE", article.quantites().livree());
    }
}
