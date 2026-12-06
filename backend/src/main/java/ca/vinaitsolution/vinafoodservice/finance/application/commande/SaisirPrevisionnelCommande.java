package ca.vinaitsolution.vinafoodservice.finance.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

/** Prévisionnel hebdomadaire d'un site saisi par son prestataire : semaine ISO et montant. */
public record SaisirPrevisionnelCommande(LocataireId locataire, UUID site, String semaine, Optional<BigDecimal> montant, Acteur auteur) {
}
