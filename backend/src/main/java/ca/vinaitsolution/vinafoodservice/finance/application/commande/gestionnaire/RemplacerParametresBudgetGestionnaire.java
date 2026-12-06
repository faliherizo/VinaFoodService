package ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.RemplacerParametresBudgetCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.VersionEnregistreeVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.ParametresBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.ParametresBudgetRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SeuilsBudget;

/** Remplace les seuils d'alerte des budgets du tenant sur la version lue (ADR 0040) ; le remplacement est consigné au journal de configuration. */
public class RemplacerParametresBudgetGestionnaire {

    private final ParametresBudgetRepository parametres;
    private final Horloge horloge;

    public RemplacerParametresBudgetGestionnaire(ParametresBudgetRepository parametres, Horloge horloge) {
        this.parametres = parametres;
        this.horloge = horloge;
    }

    @ModificationConfiguration(domaine = "finance.budgets.remplacer")
    public VersionEnregistreeVue traiter(RemplacerParametresBudgetCommande commande) {
        SeuilsBudget seuils = new SeuilsBudget(commande.seuils().avertissement().orElse(null), commande.seuils().critique().orElse(null));
        ParametresBudget courants = parametres.charger(commande.locataire()).orElseGet(() -> ParametresBudget.parDefaut(commande.locataire()));
        courants.remplacer(seuils, new Modification(commande.versionLue(), commande.auteur(), horloge.maintenant()));
        parametres.enregistrer(courants, commande.versionLue());
        return new VersionEnregistreeVue(courants.revision().version().numero());
    }
}
