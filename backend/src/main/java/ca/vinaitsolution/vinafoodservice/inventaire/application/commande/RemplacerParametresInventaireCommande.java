package ca.vinaitsolution.vinafoodservice.inventaire.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

import java.util.Optional;

/**
 * Nouveaux paramètres de l'inventaire du tenant, sur la version lue (0 : jamais enregistrés). Sans délai d'échéance, celui par
 * défaut (3 jours) : un remplacement est complet.
 */
public record RemplacerParametresInventaireCommande(LocataireId locataire, Reglage reglage, VersionAgregat versionLue, Acteur auteur) {

    /** Seuil d'écart, comptage à l'aveugle, délai d'échéance, tels que saisis. */
    public record Reglage(Optional<Integer> seuilEcart, Optional<Boolean> comptageAveugle, Optional<Integer> delaiEcheanceJours) {
    }
}
