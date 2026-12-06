package ca.vinaitsolution.vinafoodservice.finance.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

/** Débours constaté sur une facture : date, montant et référence du paiement. */
public record SaisirDeboursCommande(LocataireId locataire, UUID facture, Saisie saisie, Acteur auteur) {

    /** Valeurs saisies, toutes facultatives pour que chaque erreur soit rendue par champ. */
    public record Saisie(Optional<LocalDate> date, Optional<BigDecimal> montant, Optional<String> reference) {
    }
}
