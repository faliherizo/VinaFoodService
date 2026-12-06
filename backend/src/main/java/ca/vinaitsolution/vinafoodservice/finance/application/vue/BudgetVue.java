package ca.vinaitsolution.vinafoodservice.finance.application.vue;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

/**
 * Budget d'un site pour un exercice dans une liste (EF-51) : prestataire, état et numéro de la révision courante, révision approuvée,
 * montant annuel de la révision courante, devise et version.
 */
public record BudgetVue(UUID id, Lieu lieu, int exercice, String etat, Revisions revisions, BigDecimal montantAnnuel, String devise,
                        long version) {

    /** Site (son nom, résolu par l'organisation) et prestataire (son nom à la saisie). */
    public record Lieu(UUID siteId, String siteNom, UUID prestataireId, String prestataireNom) {

        public Lieu avecSiteNom(String nom) {
            return new Lieu(siteId, nom, prestataireId, prestataireNom);
        }
    }

    /** Révision courante et dernière révision approuvée. */
    public record Revisions(int courante, Optional<Integer> approuvee) {
    }

    public BudgetVue avecSiteNom(String nom) {
        return new BudgetVue(id, lieu.avecSiteNom(nom), exercice, etat, revisions, montantAnnuel, devise, version);
    }
}
