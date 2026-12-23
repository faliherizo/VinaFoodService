package ca.vinaitsolution.vinafoodservice.incident.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

import java.util.Objects;

/**
 * Remplacement des règles de détection du tenant sur la version lue (ADR 0196, ADR 0040) : une règle par genre d'activité ; une règle
 * ou une valeur absente est refusée sur son champ.
 */
public record RemplacerSeuilsCommande(LocataireId locataire, VersionAgregat versionLue, RegleSaisie echecsAuthentification,
                                      RegleSaisie exports, Acteur auteur) {

    /** Seuil et fenêtre en minutes, tels que saisis. */
    public record RegleSaisie(Integer seuil, Integer fenetreMinutes) {
    }

    public RemplacerSeuilsCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(versionLue, "versionLue");
        Objects.requireNonNull(auteur, "auteur");
    }
}
