package ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.RemplacerParametresControleCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.VersionEnregistreeVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.ParametresControle;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.ParametresControleRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ReponseDemandes;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SeuilDoubleControle;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ToleranceEcart;

/**
 * Remplace les paramètres du contrôle des prix du tenant (tolérances, seuil de double contrôle, canaux de
 * réponse aux demandes) sur la version lue (ADR 0040) ; le
 * remplacement est consigné au journal de configuration.
 */
public class RemplacerParametresControleGestionnaire {

    private final ParametresControleRepository parametres;
    private final Horloge horloge;

    public RemplacerParametresControleGestionnaire(ParametresControleRepository parametres, Horloge horloge) {
        this.parametres = parametres;
        this.horloge = horloge;
    }

    @ModificationConfiguration(domaine = "finance.controle-prix.remplacer")
    public VersionEnregistreeVue traiter(RemplacerParametresControleCommande commande) {
        RemplacerParametresControleCommande.Valeurs valeurs = commande.valeurs();
        ToleranceEcart tolerance = new ToleranceEcart(valeurs.tolerancePourcentage().orElse(null), valeurs.toleranceMontant().orElse(null));
        SeuilDoubleControle seuil = new SeuilDoubleControle(valeurs.seuilDoubleControle());
        ReponseDemandes reponseDemandes = ReponseDemandes.de(valeurs.reponseDemandes());
        ParametresControle courants = parametres.charger(commande.locataire())
                .orElseGet(() -> ParametresControle.parDefaut(commande.locataire()));
        courants.remplacer(new ParametresControle.Reglages(tolerance, seuil, reponseDemandes), new Modification(commande.versionLue(), commande.auteur(), horloge.maintenant()));
        parametres.enregistrer(courants, commande.versionLue());
        return new VersionEnregistreeVue(courants.revision().version().numero());
    }
}
