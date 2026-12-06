package ca.vinaitsolution.vinafoodservice.traiteur.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

import java.util.Objects;

/** Remplacement du délai minimal du tenant sur la version lue (ADR 0040). */
public record RemplacerParametresTraiteurCommande(LocataireId locataire, VersionAgregat versionLue, Integer delaiMinimalHeures,
                                                  Acteur auteur) {

    public RemplacerParametresTraiteurCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(versionLue, "versionLue");
        Objects.requireNonNull(auteur, "auteur");
    }
}
