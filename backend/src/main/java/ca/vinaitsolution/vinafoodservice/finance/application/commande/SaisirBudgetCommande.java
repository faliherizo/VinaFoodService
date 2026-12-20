package ca.vinaitsolution.vinafoodservice.finance.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Saisie du budget d'un site pour un exercice : site, prestataire, exercice, douze montants mensuels, devise (celle de tenue par défaut)
 * et période de service (par défaut, celle où le prestataire dessert le site ; ADR 0173).
 */
public record SaisirBudgetCommande(LocataireId locataire, Saisie saisie, Acteur auteur) {

    /** Valeurs saisies, toutes facultatives pour que chaque erreur soit rendue par champ. */
    public record Saisie(Optional<UUID> site, Optional<UUID> prestataire, Optional<Integer> exercice, List<Optional<BigDecimal>> montants,
                         Optional<String> devise, Periode periode) {

        public Saisie {
            montants = List.copyOf(montants);
        }
    }

    /** Bornes saisies de la période de service ; une borne absente prend celle de l'exercice, deux : la période d'affectation. */
    public record Periode(Optional<LocalDate> du, Optional<LocalDate> au) {

        public static final Periode AFFECTATION = new Periode(Optional.empty(), Optional.empty());
    }
}
