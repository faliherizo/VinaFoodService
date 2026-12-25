package ca.vinaitsolution.vinafoodservice.finance.infrastructure.approvisionnement.adaptateur;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.ReceptionsPubliees;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.CommandeRecuePublieeVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.port.AchatsFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.AchatFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Valorisation;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

/**
 * Couche anticorruption vers le port publié des réceptions de l'approvisionnement : valeur commandée (quantités commandées × prix
 * figés) et, réception attestée, valeur gardée (quantités gardées × prix figés), chaque ligne au cent ; annulation après l'envoi.
 */
@Component
public class AchatsFinanceAdaptateur implements AchatsFinance {

    private final ReceptionsPubliees receptions;

    public AchatsFinanceAdaptateur(ReceptionsPubliees receptions) {
        this.receptions = receptions;
    }

    @Override
    public Optional<AchatFinanceVue> achat(LocataireId locataire, CommandeId commande) {
        return receptions.commandes(locataire, Set.of(commande.valeur())).stream().findFirst().map(AchatsFinanceAdaptateur::achat);
    }

    static AchatFinanceVue achat(CommandeRecuePublieeVue commande) {
        BigDecimal commandee = valeur(commande, CommandeRecuePublieeVue.Article::commandee);
        Optional<AchatFinanceVue.ReceptionFinance> reception = commande.livraison()
                .filter(CommandeRecuePublieeVue.Livraison::estAttestee)
                .map(livraison -> new AchatFinanceVue.ReceptionFinance(livraison.livreeLe(),
                        valeur(commande, article -> article.gardee().orElse(BigDecimal.ZERO))));
        return new AchatFinanceVue(commande.numero(), commande.destination().site(), commandee, reception, commande.estAnnulee());
    }

    private static BigDecimal valeur(CommandeRecuePublieeVue commande, Function<CommandeRecuePublieeVue.Article, BigDecimal> quantite) {
        return commande.articles().stream().map(article -> quantite.apply(article).multiply(article.prix())
                        .setScale(Valorisation.DECIMALES_MONTANT, RoundingMode.HALF_UP))
                .reduce(BigDecimal.ZERO.setScale(Valorisation.DECIMALES_MONTANT), BigDecimal::add);
    }
}
