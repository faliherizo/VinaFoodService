package ca.vinaitsolution.vinafoodservice.synchronisation.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

import java.util.Objects;

/** Remplacement de la durée de vie hors ligne du tenant sur la version lue (VF-40, ADR 0040) ; la durée saisie peut manquer. */
public record RemplacerParametresSynchronisationCommande(LocataireId locataire, VersionAgregat versionLue, Integer dureeHorsLigneHeures,
                                                         Acteur auteur) {

    public RemplacerParametresSynchronisationCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(versionLue, "versionLue");
        Objects.requireNonNull(auteur, "auteur");
    }
}
