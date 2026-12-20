package ca.vinaitsolution.vinafoodservice.finance.application.vue;

import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PeriodeService;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

/**
 * Budget d'un site pour un exercice dans une liste (EF-51) : prestataire, état et numéro de la révision courante, révision approuvée,
 * montant annuel de la révision courante, devise et version.
 */
public record BudgetVue(UUID id, Lieu lieu, int exercice, String etat, Revisions revisions, BigDecimal montantAnnuel, String devise,
                        long version) {

    /** Site (son nom, résolu par l'organisation), prestataire (son nom à la saisie) et sa période de service (ADR 0173). */
    public record Lieu(UUID siteId, String siteNom, UUID prestataireId, String prestataireNom, PeriodeService periode) {

        public Lieu avecSiteNom(String nom) {
            return new Lieu(siteId, nom, prestataireId, prestataireNom, periode);
        }
    }

    /** Révision courante et dernière révision approuvée. */
    public record Revisions(int courante, Optional<Integer> approuvee) {
    }

    public BudgetVue avecSiteNom(String nom) {
        return new BudgetVue(id, lieu.avecSiteNom(nom), exercice, etat, revisions, montantAnnuel, devise, version);
    }
}
