package ca.vinaitsolution.vinafoodservice.finance.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Nouvelle révision d'un budget, en brouillon, sur la version lue : douze montants mensuels. */
public record ReviserBudgetCommande(LocataireId locataire, UUID budget, VersionAgregat versionLue, List<Optional<BigDecimal>> montants,
                                    Acteur auteur) {

    public ReviserBudgetCommande {
        montants = List.copyOf(montants);
    }
}
