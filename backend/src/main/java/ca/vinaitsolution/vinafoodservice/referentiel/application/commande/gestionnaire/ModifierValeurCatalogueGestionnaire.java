package ca.vinaitsolution.vinafoodservice.referentiel.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.ModifierValeurCatalogueCommande;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite.ValeurCatalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.exception.ValeurCatalogueIntrouvable;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.port.ValeurCatalogueRepository;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.Libelles;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.OrdreAffichage;

import java.util.Optional;

/** Modifie libellés et ordre d'une valeur, sans toucher à son code ni à sa période d'effet (règle 4). */
public class ModifierValeurCatalogueGestionnaire {

    private final ValeurCatalogueRepository valeurs;

    public ModifierValeurCatalogueGestionnaire(ValeurCatalogueRepository valeurs) {
        this.valeurs = valeurs;
    }

    @ModificationConfiguration(domaine = "referentiel.valeur.modifier", objet = "valeur")
    public void traiter(ModifierValeurCatalogueCommande commande) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<Libelles> libelles = erreurs.champ(() -> new Libelles(commande.libelles()));
        Optional<OrdreAffichage> ordre = erreurs.champ(() -> new OrdreAffichage(commande.ordre()));
        erreurs.verifier();
        ValeurCatalogue valeur = valeurs.charger(commande.locataire(), commande.valeur())
                .filter(trouvee -> trouvee.appartientA(commande.catalogue()))
                .orElseThrow(ValeurCatalogueIntrouvable::new);
        valeur.modifier(new ValeurCatalogue.Presentation(libelles.orElseThrow(), ordre.orElseThrow()));
        valeurs.mettreAJour(valeur);
    }
}
