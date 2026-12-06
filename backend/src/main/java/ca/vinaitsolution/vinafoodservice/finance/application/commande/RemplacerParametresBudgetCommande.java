package ca.vinaitsolution.vinafoodservice.finance.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

import java.math.BigDecimal;
import java.util.Optional;

/** Remplacement des seuils d'alerte des budgets sur la version lue. */
public record RemplacerParametresBudgetCommande(LocataireId locataire, VersionAgregat versionLue, Seuils seuils, Acteur auteur) {

    /** Seuils d'avertissement et critique, en pourcentage. */
    public record Seuils(Optional<BigDecimal> avertissement, Optional<BigDecimal> critique) {
    }
}
