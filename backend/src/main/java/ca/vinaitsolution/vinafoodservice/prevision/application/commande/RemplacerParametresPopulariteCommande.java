package ca.vinaitsolution.vinafoodservice.prevision.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

import java.util.Objects;

/** Remplacement des paramètres de la popularité du tenant sur la version lue (VF-17 ; ADR 0040). */
public record RemplacerParametresPopulariteCommande(LocataireId locataire, VersionAgregat versionLue, Reglage reglage, Acteur auteur) {

    /** Stratégie, fenêtre d'historique, demi-largeur de la saison et minimum d'observations saisis. */
    public record Reglage(String strategie, Integer fenetreJours, Integer ecartSaisonJours, Integer minimumObservations) {
    }

    public RemplacerParametresPopulariteCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(versionLue, "versionLue");
        Objects.requireNonNull(reglage, "reglage");
        Objects.requireNonNull(auteur, "auteur");
    }
}
