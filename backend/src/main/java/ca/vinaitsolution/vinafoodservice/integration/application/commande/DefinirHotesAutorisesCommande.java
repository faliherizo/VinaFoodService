package ca.vinaitsolution.vinafoodservice.integration.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

import java.util.List;

/** Hôtes autorisés des connecteurs, remplacés en bloc sur la version lue. */
public record DefinirHotesAutorisesCommande(LocataireId locataire, List<String> hotes, VersionAgregat versionLue, Acteur auteur) {

    public DefinirHotesAutorisesCommande {
        hotes = hotes == null ? List.of() : List.copyOf(hotes);
    }
}
