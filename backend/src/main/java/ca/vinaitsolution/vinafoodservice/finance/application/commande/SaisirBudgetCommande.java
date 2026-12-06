package ca.vinaitsolution.vinafoodservice.finance.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Saisie du budget d'un site pour un exercice : site, prestataire, exercice, douze montants mensuels et devise (CAD par défaut). */
public record SaisirBudgetCommande(LocataireId locataire, Saisie saisie, Acteur auteur) {

    /** Valeurs saisies, toutes facultatives pour que chaque erreur soit rendue par champ. */
    public record Saisie(Optional<UUID> site, Optional<UUID> prestataire, Optional<Integer> exercice, List<Optional<BigDecimal>> montants,
                         Optional<String> devise) {

        public Saisie {
            montants = List.copyOf(montants);
        }
    }
}
