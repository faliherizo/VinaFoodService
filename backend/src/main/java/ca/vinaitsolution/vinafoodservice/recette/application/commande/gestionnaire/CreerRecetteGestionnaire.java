package ca.vinaitsolution.vinafoodservice.recette.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.CreerRecetteCommande;
import ca.vinaitsolution.vinafoodservice.recette.application.port.ReferencesRecette;
import ca.vinaitsolution.vinafoodservice.recette.application.validator.FicheValidation;
import ca.vinaitsolution.vinafoodservice.recette.domaine.entite.Recette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.PermissionRecette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Portions;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.RecetteId;

import java.util.Optional;

/**
 * Inscrit une recette au bottin (EF-01) : mets unique dans le tenant, type de plat en vigueur, portions de base ; sa version 1 naît
 * en brouillon. Toutes les erreurs de champ sont rendues ensemble.
 */
public class CreerRecetteGestionnaire extends EditionRecetteGestionnaire {

    private final FicheValidation fiches;
    private final GenerateurIdentifiant generateur;

    public CreerRecetteGestionnaire(Services services, ReferencesRecette references, GenerateurIdentifiant generateur) {
        super(services);
        this.fiches = new FicheValidation(references);
        this.generateur = generateur;
    }

    @ModificationConfiguration(domaine = "recette.recette.creer")
    public RecetteId traiter(CreerRecetteCommande commande) {
        exigerPortee(PermissionRecette.ECRIRE);
        ErreursValidation erreurs = new ErreursValidation();
        Optional<Recette.Fiche> fiche = fiches.lire(commande.locataire(), commande.fiche(), Optional.empty(), erreurs);
        Optional<Portions> portions = erreurs.champ(() -> Portions.lire(commande.portionsBase().orElse(null)));
        erreurs.verifier();
        Recette recette = Recette.nouvelle(new Recette.Identite(new RecetteId(generateur.nouveau()), commande.locataire()),
                fiche.orElseThrow(), portions.orElseThrow(), Revision.initiale(commande.auteur(), services().horloge().maintenant()));
        services().recettes().ajouter(recette);
        return recette.id();
    }
}
