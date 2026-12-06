package ca.vinaitsolution.vinafoodservice.prevision.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

import java.util.Objects;

/** Remplacement des paramètres des quantités recommandées du tenant sur la version lue (VF-18 ; ADR 0040). */
public record RemplacerParametresQuantitesCommande(LocataireId locataire, VersionAgregat versionLue, Reglage reglage, Acteur auteur) {

    /** Stratégie, fenêtre d'historique, minimum d'observations et déduction des surplus saisis. */
    public record Reglage(String strategie, Integer fenetreJours, Integer minimumObservations, Boolean deduireSurplus) {
    }

    public RemplacerParametresQuantitesCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(versionLue, "versionLue");
        Objects.requireNonNull(reglage, "reglage");
        Objects.requireNonNull(auteur, "auteur");
    }
}
