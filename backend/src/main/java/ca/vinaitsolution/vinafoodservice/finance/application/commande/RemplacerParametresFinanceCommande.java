package ca.vinaitsolution.vinafoodservice.finance.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

import java.math.BigDecimal;
import java.util.Optional;

/** Remplacement du seuil d'approbation des transferts sur la version lue (ADR 0040) ; vide : aucun seuil. */
public record RemplacerParametresFinanceCommande(LocataireId locataire, VersionAgregat versionLue, Optional<BigDecimal> seuilApprobation,
                                                 Acteur auteur) {
}
