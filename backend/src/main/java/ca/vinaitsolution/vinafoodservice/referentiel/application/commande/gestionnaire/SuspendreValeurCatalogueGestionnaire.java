package ca.vinaitsolution.vinafoodservice.referentiel.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.SuspendreValeurCatalogueCommande;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite.ValeurCatalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.exception.ValeurCatalogueIntrouvable;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.port.ValeurCatalogueRepository;

/**
 * Suspend une valeur (MT-04 bis, règle 2) : elle n'est plus proposée dans les listes de choix ; les données qui la référencent
 * et la résolution des correspondances existantes ne changent pas.
 */
public class SuspendreValeurCatalogueGestionnaire {

    private final ValeurCatalogueRepository valeurs;

    public SuspendreValeurCatalogueGestionnaire(ValeurCatalogueRepository valeurs) {
        this.valeurs = valeurs;
    }

    @ModificationConfiguration(domaine = "referentiel.valeur.suspendre", objet = "valeur")
    public void traiter(SuspendreValeurCatalogueCommande commande) {
        ValeurCatalogue valeur = valeurs.charger(commande.locataire(), commande.valeur())
                .filter(trouvee -> trouvee.appartientA(commande.catalogue()))
                .orElseThrow(ValeurCatalogueIntrouvable::new);
        valeur.suspendre();
        valeurs.mettreAJour(valeur);
    }
}
