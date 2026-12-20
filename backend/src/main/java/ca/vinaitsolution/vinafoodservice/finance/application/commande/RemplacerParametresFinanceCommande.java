package ca.vinaitsolution.vinafoodservice.finance.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

/**
 * Remplacement des paramètres financiers sur la version lue (ADR 0040) : seuil d'approbation des transferts (vide : aucun seuil) et
 * devise de tenue (vide : inchangée ; ADR 0172).
 */
public record RemplacerParametresFinanceCommande(LocataireId locataire, VersionAgregat versionLue, Reglages reglages, Acteur auteur) {

    /** Seuil saisi et devise de tenue saisie. */
    public record Reglages(Optional<BigDecimal> seuilApprobation, Optional<String> deviseTenue) {

        public Reglages {
            Objects.requireNonNull(seuilApprobation, "seuilApprobation");
            Objects.requireNonNull(deviseTenue, "deviseTenue");
        }
    }
}
