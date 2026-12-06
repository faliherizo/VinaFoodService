package ca.vinaitsolution.vinafoodservice.production.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

import java.util.Objects;

/** Remplacement des paramètres de production du tenant sur la version lue (ADR 0040). */
public record RemplacerParametresProductionCommande(LocataireId locataire, VersionAgregat versionLue, Reglage reglage,
                                                    Acteur auteur) {

    /** Seuil d'écart et durée de conservation des surplus saisis. */
    public record Reglage(Integer seuilEcartPourcentage, Integer dureeConservationSurplusJours) {
    }

    public RemplacerParametresProductionCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(versionLue, "versionLue");
        Objects.requireNonNull(reglage, "reglage");
        Objects.requireNonNull(auteur, "auteur");
    }
}
