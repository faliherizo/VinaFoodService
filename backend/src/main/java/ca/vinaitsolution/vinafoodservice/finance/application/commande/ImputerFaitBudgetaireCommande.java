package ca.vinaitsolution.vinafoodservice.finance.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FaitBudgetaire;

import java.util.Objects;

/** Imputation au budget d'un fait d'achat ou d'écritures directes (VF-22, VF-41), à l'émission ou à la reprise. */
public record ImputerFaitBudgetaireCommande(LocataireId locataire, FaitBudgetaire fait) {

    public ImputerFaitBudgetaireCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(fait, "fait");
    }
}
