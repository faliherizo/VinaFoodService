package ca.vinaitsolution.vinafoodservice.finance.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FaitBudgetaire;

import java.util.Objects;

/** Premier échec de l'imputation d'un fait : consigné dans la file de reprise avec le code de l'échec (nom d'exception). */
public record ConsignerImputationEnEchecCommande(LocataireId locataire, FaitBudgetaire fait, String code) {

    public ConsignerImputationEnEchecCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(fait, "fait");
        Objects.requireNonNull(code, "code");
    }
}
