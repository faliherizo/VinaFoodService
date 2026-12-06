package ca.vinaitsolution.vinafoodservice.finance.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.AchatFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.CommandeId;

import java.util.Optional;

/** Couche anticorruption vers les commandes envoyées et leurs réceptions (module approvisionnement, port publié). */
public interface AchatsFinance {

    /** Vide si la commande est inconnue, d'un autre tenant ou pas encore envoyée. */
    Optional<AchatFinanceVue> achat(LocataireId locataire, CommandeId commande);
}
