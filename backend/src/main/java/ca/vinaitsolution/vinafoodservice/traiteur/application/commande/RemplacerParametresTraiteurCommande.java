package ca.vinaitsolution.vinafoodservice.traiteur.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

import java.util.Objects;

/** Remplacement du délai minimal et de l'avis au résident par courriel du tenant, sur la version lue (ADR 0040, ADR 0171). */
public record RemplacerParametresTraiteurCommande(LocataireId locataire, VersionAgregat versionLue, Integer delaiMinimalHeures,
                                                  boolean estAvisCourrielActif, Acteur auteur) {

    public RemplacerParametresTraiteurCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(versionLue, "versionLue");
        Objects.requireNonNull(auteur, "auteur");
    }
}
