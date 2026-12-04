package ca.vinaitsolution.vinafoodservice.recette.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.ModifierFicheRecetteCommande;
import ca.vinaitsolution.vinafoodservice.recette.application.port.ReferencesRecette;
import ca.vinaitsolution.vinafoodservice.recette.application.validator.FicheValidation;
import ca.vinaitsolution.vinafoodservice.recette.domaine.entite.Recette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.PermissionRecette;

import java.util.Optional;

/** Modifie le mets et le type de plat d'une recette sur la version d'agrégat lue (EF-01, ADR 0040). */
public class ModifierFicheRecetteGestionnaire extends EditionRecetteGestionnaire {

    private final FicheValidation fiches;

    public ModifierFicheRecetteGestionnaire(Services services, ReferencesRecette references) {
        super(services);
        this.fiches = new FicheValidation(references);
    }

    @ModificationConfiguration(domaine = "recette.recette.modifier", objet = "recette")
    public VersionAgregat traiter(ModifierFicheRecetteCommande commande) {
        Recette courante = charger(PermissionRecette.ECRIRE, commande.locataire(), commande.recette());
        ErreursValidation erreurs = new ErreursValidation();
        Optional<Recette.Fiche> fiche = fiches.lire(commande.locataire(), commande.saisie(), Optional.of(courante.fiche().typePlat()),
                erreurs);
        erreurs.verifier();
        return enregistrer(courante.modifierFiche(fiche.orElseThrow(), modification(commande.versionLue(), commande.auteur())),
                commande.versionLue());
    }
}
