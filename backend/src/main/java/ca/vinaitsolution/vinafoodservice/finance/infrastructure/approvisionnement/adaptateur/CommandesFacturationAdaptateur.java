package ca.vinaitsolution.vinafoodservice.finance.infrastructure.approvisionnement.adaptateur;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.ReceptionsPubliees;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.CommandeRecuePublieeVue;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.port.CommandesFacturation;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.CommandeFactureeVue;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Couche anticorruption vers le port publié des réceptions de l'approvisionnement : aucun de ses types ne traverse la frontière. */
@Component
public class CommandesFacturationAdaptateur implements CommandesFacturation {

    private final ReceptionsPubliees receptions;

    public CommandesFacturationAdaptateur(ReceptionsPubliees receptions) {
        this.receptions = receptions;
    }

    @Override
    public Optional<CommandeFactureeVue> commande(LocataireId locataire, String numero) {
        return receptions.commande(locataire, numero).map(CommandesFacturationAdaptateur::commande);
    }

    @Override
    @LectureComposeeBornee(borne = "≤ 300 commandes, celles des factures d'une semaine contrôlée")
    public List<CommandeFactureeVue> commandes(LocataireId locataire, Set<UUID> commandes) {
        return receptions.commandes(locataire, commandes).stream().map(CommandesFacturationAdaptateur::commande).toList();
    }

    private static CommandeFactureeVue commande(CommandeRecuePublieeVue publiee) {
        return new CommandeFactureeVue(publiee.id(), publiee.numero(), publiee.destination().site(), publiee.destination().fournisseur(),
                publiee.livraison().map(livraison -> new CommandeFactureeVue.Livraison(livraison.livreeLe(), livraison.estAttestee())),
                publiee.articles().stream().map(article -> new CommandeFactureeVue.Article(article.denree(), article.nom(),
                        new CommandeFactureeVue.Produit(article.produit().article(), article.produit().code(), article.produit().format()),
                        article.commandee(), article.prix(), article.gardee())).toList());
    }
}
