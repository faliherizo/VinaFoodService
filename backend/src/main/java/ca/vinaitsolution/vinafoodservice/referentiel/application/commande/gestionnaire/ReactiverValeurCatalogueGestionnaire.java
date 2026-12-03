package ca.vinaitsolution.vinafoodservice.referentiel.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.ReactiverValeurCatalogueCommande;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite.ValeurCatalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.exception.ValeurCatalogueIntrouvable;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.port.ValeurCatalogueRepository;

/** Réactive une valeur suspendue (MT-04 bis, règle 3) : elle est de nouveau proposée si sa période d'effet le permet. */
public class ReactiverValeurCatalogueGestionnaire {

    private final ValeurCatalogueRepository valeurs;

    public ReactiverValeurCatalogueGestionnaire(ValeurCatalogueRepository valeurs) {
        this.valeurs = valeurs;
    }

    @ModificationConfiguration(domaine = "referentiel.valeur.reactiver", objet = "valeur")
    public void traiter(ReactiverValeurCatalogueCommande commande) {
        ValeurCatalogue valeur = valeurs.charger(commande.locataire(), commande.valeur())
                .filter(trouvee -> trouvee.appartientA(commande.catalogue()))
                .orElseThrow(ValeurCatalogueIntrouvable::new);
        valeur.reactiver();
        valeurs.mettreAJour(valeur);
    }
}
