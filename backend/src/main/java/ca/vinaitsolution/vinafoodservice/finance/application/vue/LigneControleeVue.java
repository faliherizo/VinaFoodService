package ca.vinaitsolution.vinafoodservice.finance.application.vue;

import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.EtatAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FacteursEcart;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.StatutLigneControlee;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

/**
 * Ligne de facture contrôlée (maquette 17) : sa facture, la denrée et les quantité et prix facturés, le verdict avec ses facteurs, la
 * tolérance appliquée, l'écart signé, la suite qu'il appelle et la demande en cours qui le porte déjà.
 */
public record LigneControleeVue(Facture facture, Article article, Controle controle, Optional<DemandeEnCours> demande) {

    /**
     * Facture : identifiant, numéro, fournisseur, site, date, commande, devise des prix publiés (celle de tenue), réception et
     * conversion d'une facture étrangère : devise et montant d'origine, taux (ADR 0172).
     */
    public record Facture(UUID id, String numero, Fournisseur fournisseur, Site site, LocalDate date, String commandeNumero,
                          String devise, Livraison livraison, Optional<ConversionVue> conversion) {

        public Optional<LocalDate> livreeLe() {
            return livraison.livreeLe();
        }

        public boolean receptionAttestee() {
            return livraison.estAttestee();
        }
    }

    /** Jour de livraison de la réception et son attestation. */
    public record Livraison(Optional<LocalDate> livreeLe, boolean estAttestee) {
    }

    /** Fournisseur et son nom retenu. */
    public record Fournisseur(UUID id, String nom) {
    }

    /** Site et son nom. */
    public record Site(UUID id, String nom) {
    }

    /** Denrée facturée, quantité et prix facturés (dans la devise de tenue) ; prix d'origine d'une facture étrangère. */
    public record Article(UUID denreeId, String designation, BigDecimal quantiteFacturee, BigDecimal prixFacture,
                          Optional<BigDecimal> prixOrigine) {
    }

    /** Verdict, facteurs, tolérances appliquées, écart signé et suite. */
    public record Controle(StatutLigneControlee statut, Optional<FacteursEcart> facteurs, Tolerances tolerances, BigDecimal ecart,
                           Optional<NatureAjustement> suite) {
    }

    /** Tolérance en pourcentage (celle du contrat ou du tenant) et en dollars. */
    public record Tolerances(BigDecimal pourcentage, BigDecimal montant) {
    }

    /** Demande non refusée qui porte déjà la ligne. */
    public record DemandeEnCours(UUID id, String numero, NatureAjustement nature, EtatAjustement etat) {
    }
}
