package ca.vinaitsolution.vinafoodservice.recette.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.ModifierBrouillonCommande;
import ca.vinaitsolution.vinafoodservice.recette.application.validator.ContenuValidation;
import ca.vinaitsolution.vinafoodservice.recette.domaine.entite.Recette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.entite.VersionRecette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.exception.BrouillonAbsent;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ContenuVersion;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.PermissionRecette;

/** Remplace le contenu du brouillon d'une recette (EF-03, EF-04, EF-06), sur la version d'agrégat lue (ADR 0040). */
public class ModifierBrouillonGestionnaire extends EditionRecetteGestionnaire {

    private final ContenuValidation validation;

    public ModifierBrouillonGestionnaire(Services services, ContenuValidation validation) {
        super(services);
        this.validation = validation;
    }

    @ModificationConfiguration(domaine = "recette.brouillon.modifier", objet = "recette")
    public VersionAgregat traiter(ModifierBrouillonCommande commande) {
        Recette courante = charger(PermissionRecette.PROPOSER, commande.locataire(), commande.recette());
        VersionRecette brouillon = courante.brouillon().orElseThrow(BrouillonAbsent::new);
        ContenuVersion contenu = validation.valider(commande.locataire(), commande.saisie(), brouillon.contenu());
        return enregistrer(courante.modifierBrouillon(contenu, modification(commande.versionLue(), commande.auteur())),
                commande.versionLue());
    }
}
