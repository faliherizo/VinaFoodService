package ca.vinaitsolution.vinafoodservice.finance.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.PrixFactureePublieVue;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Port publié par la finance (VF-60, contrôle de cohérence « prix facturé hors prix convenu », EF-63) : les lignes des factures datées
 * sur une période, aux sites donnés, rapprochées d'une réception attestée et d'un prix convenu au contrat d'approvisionnement en
 * vigueur le jour de la livraison — le même rapprochement que le contrôle hebdomadaire (ADR 0147). Une ligne sans réception attestée
 * ou dont la référence n'est que le prix de la liste n'est pas rendue. Aucune portée d'utilisateur n'est appliquée : le lecteur
 * vérifie la sienne. Identifiants bruts : aucun type du module ne traverse la frontière.
 */
public interface PrixFacturesPublies {

    /** Factures lues au plus par lecture. */
    int FACTURES_MAX = 1_500;

    /**
     * Lignes rapprochées, chaque liste dans l'ordre des factures (date, fournisseur, numéro) puis de leurs lignes ; un site sans ligne
     * rapprochée est absent.
     *
     * @throws IllegalArgumentException au-delà de {@value #FACTURES_MAX} factures (jamais une lecture tronquée)
     */
    @LectureComposeeBornee(borne = "≤ 200 sites, ≤ 31 jours ; ≤ 1 500 factures, réceptions par lots de 300, prix une lecture par facture")
    Map<UUID, List<PrixFactureePublieVue>> lignes(LocataireId locataire, Demande demande);

    /** Sites lus et jours des factures, bornes incluses. */
    record Demande(Set<UUID> sites, LocalDate du, LocalDate au) {

        public Demande {
            sites = Set.copyOf(sites);
            Objects.requireNonNull(du, "du");
            Objects.requireNonNull(au, "au");
        }
    }
}
