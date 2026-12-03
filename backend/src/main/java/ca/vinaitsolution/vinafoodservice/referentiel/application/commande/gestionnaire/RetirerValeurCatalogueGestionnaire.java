package ca.vinaitsolution.vinafoodservice.referentiel.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.RetirerValeurCatalogueCommande;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite.ValeurCatalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.exception.ValeurCatalogueIntrouvable;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.port.ValeurCatalogueRepository;

/** Retire une valeur à une date (MT-04, CA-3) : elle reste dans l'historique, jamais supprimée. */
public class RetirerValeurCatalogueGestionnaire {

    private final ValeurCatalogueRepository valeurs;

    public RetirerValeurCatalogueGestionnaire(ValeurCatalogueRepository valeurs) {
        this.valeurs = valeurs;
    }

    @ModificationConfiguration(domaine = "referentiel.valeur.retirer", objet = "valeur")
    public void traiter(RetirerValeurCatalogueCommande commande) {
        ValeurCatalogue valeur = valeurs.charger(commande.locataire(), commande.valeur())
                .filter(trouvee -> trouvee.appartientA(commande.catalogue()))
                .orElseThrow(ValeurCatalogueIntrouvable::new);
        valeur.retirer(commande.date());
        valeurs.mettreAJour(valeur);
    }
}
