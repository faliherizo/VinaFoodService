package ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.RemplacerParametresFinanceCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.VersionEnregistreeVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.ParametresFinance;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.ParametresFinanceRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SeuilApprobation;

/**
 * Remplace le seuil d'approbation des transferts du tenant sur la version lue (ADR 0040) ; le remplacement est consigné au journal
 * de configuration.
 */
public class RemplacerParametresFinanceGestionnaire {

    private final ParametresFinanceRepository parametres;
    private final Horloge horloge;

    public RemplacerParametresFinanceGestionnaire(ParametresFinanceRepository parametres, Horloge horloge) {
        this.parametres = parametres;
        this.horloge = horloge;
    }

    @ModificationConfiguration(domaine = "finance.parametres.remplacer")
    public VersionEnregistreeVue traiter(RemplacerParametresFinanceCommande commande) {
        SeuilApprobation seuil = new SeuilApprobation(commande.seuilApprobation());
        ParametresFinance courants = parametres.charger(commande.locataire()).orElseGet(() -> ParametresFinance.parDefaut(commande.locataire()));
        courants.remplacer(seuil, new Modification(commande.versionLue(), commande.auteur(), horloge.maintenant()));
        parametres.enregistrer(courants, commande.versionLue());
        return new VersionEnregistreeVue(courants.revision().version().numero());
    }
}
