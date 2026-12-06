package ca.vinaitsolution.vinafoodservice.finance.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Budget reçu du système comptable (VF-27, I7) : site (centre de coûts traduit), exercice, douze montants mensuels et devise, tels que
 * reçus ; le compte de service du connecteur en est l'auteur.
 */
public record ImporterBudgetComptableCommande(LocataireId locataire, UUID site, int exercice, List<Optional<BigDecimal>> montants,
                                              Optional<String> devise, Acteur auteur) {

    public ImporterBudgetComptableCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(site, "site");
        montants = List.copyOf(montants);
        Objects.requireNonNull(devise, "devise");
        Objects.requireNonNull(auteur, "auteur");
    }
}
