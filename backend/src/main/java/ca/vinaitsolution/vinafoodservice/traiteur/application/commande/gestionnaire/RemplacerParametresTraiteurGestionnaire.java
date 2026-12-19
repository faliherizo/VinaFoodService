package ca.vinaitsolution.vinafoodservice.traiteur.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.RemplacerParametresTraiteurCommande;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.ParametresTraiteurVue;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.entite.ParametresTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.port.ParametresTraiteurRepository;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.DelaiMinimal;

/**
 * Remplace le délai minimal du tenant et l'activation de l'avis au résident par courriel (ADR 0171) sur la version lue (ADR 0040). Le service de traiteur reste hors du journal de configuration
 * (ADR 0145) : l'auteur et l'instant de la version courante sont tenus avec les paramètres.
 */
public class RemplacerParametresTraiteurGestionnaire {

    private final ParametresTraiteurRepository parametres;
    private final Horloge horloge;

    public RemplacerParametresTraiteurGestionnaire(ParametresTraiteurRepository parametres, Horloge horloge) {
        this.parametres = parametres;
        this.horloge = horloge;
    }

    public ParametresTraiteurVue traiter(RemplacerParametresTraiteurCommande commande) {
        ParametresTraiteur.Reglages reglages = new ParametresTraiteur.Reglages(DelaiMinimal.lire(commande.delaiMinimalHeures()),
                commande.estAvisCourrielActif());
        ParametresTraiteur courants = parametres.charger(commande.locataire())
                .orElseGet(() -> ParametresTraiteur.parDefaut(commande.locataire()));
        courants.remplacer(reglages, new Modification(commande.versionLue(), commande.auteur(), horloge.maintenant()));
        parametres.enregistrer(courants, commande.versionLue());
        return new ParametresTraiteurVue(reglages.delai().heures(), reglages.estAvisCourrielActif(),
                courants.revision().version().numero());
    }
}
