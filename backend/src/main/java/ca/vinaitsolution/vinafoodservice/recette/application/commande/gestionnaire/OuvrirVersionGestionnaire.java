package ca.vinaitsolution.vinafoodservice.recette.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.OuvrirVersionCommande;
import ca.vinaitsolution.vinafoodservice.recette.domaine.entite.Recette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.PermissionRecette;

/** Ouvre un brouillon, copie de la version active, sur la version d'agrégat lue (ADR 0113) ; rend son numéro et la nouvelle version. */
public class OuvrirVersionGestionnaire extends EditionRecetteGestionnaire {

    /** Brouillon ouvert : son numéro et la nouvelle version d'agrégat de la recette. */
    public record Ouverture(int numero, VersionAgregat version) {
    }

    public OuvrirVersionGestionnaire(Services services) {
        super(services);
    }

    @ModificationConfiguration(domaine = "recette.version.ouvrir", objet = "recette")
    public Ouverture traiter(OuvrirVersionCommande commande) {
        Recette courante = charger(PermissionRecette.PROPOSER, commande.locataire(), commande.recette());
        Recette ouverte = courante.ouvrirVersion(modification(commande.versionLue(), commande.auteur()));
        return new Ouverture(ouverte.brouillon().orElseThrow().numero(), enregistrer(ouverte, commande.versionLue()));
    }
}
