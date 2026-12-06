package ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.RetraitParInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.BornesQuantite;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.CongelationId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DureeConservation;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DureeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Ecriture;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Emplacement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.ProduitCongele;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.TypeProduitCongele;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.UniteId;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/**
 * Inscription au registre de congélation (EF-44 ; ADR 0133) : produit, quantité, jour de congélation, durée de conservation du
 * référentiel, emplacement et date limite d'utilisation <em>calculée</em> ; auteur et instant de l'écriture (traçabilité). En ajout
 * seul : on sort un produit du congélateur par un retrait, jamais en modifiant l'inscription.
 */
public record Congelation(CongelationId id, Ecriture ecriture, ProduitCongele produit, Quantite quantite, Conservation conservation,
                          Emplacement emplacement) {

    public static final String QUANTITE_DEPASSEE = "inventaire.congelation.quantite-depassee";

    /** Quantité congelée : dans l'unité principale de la denrée, ou en portions (sans unité) pour un surplus. */
    public record Quantite(BigDecimal valeur, Optional<UniteId> unite) {

        /** @throws ValidationEchouee sur {@code quantite} nulle, négative ou hors des bornes */
        public Quantite {
            Objects.requireNonNull(valeur, "valeur");
            Objects.requireNonNull(unite, "unite");
            if (valeur.signum() <= 0 || !BornesQuantite.dansLesBornes(valeur)) {
                throw ValidationEchouee.surLeChamp("quantite", BornesQuantite.QUANTITE_INVALIDE);
            }
        }
    }

    /** Jour de congélation et durée de conservation choisie dans le référentiel du tenant. */
    public record Conservation(LocalDate congeleLe, DureeId duree, DureeConservation dureeConservation) {

        public Conservation {
            Objects.requireNonNull(congeleLe, "congeleLe");
            Objects.requireNonNull(duree, "duree");
            Objects.requireNonNull(dureeConservation, "dureeConservation");
        }

        /** Date limite d'utilisation : jamais saisie, toujours calculée. */
        public LocalDate utiliserAuPlusTard() {
            return dureeConservation.limite(congeleLe);
        }
    }

    public Congelation {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(ecriture, "ecriture");
        Objects.requireNonNull(produit, "produit");
        Objects.requireNonNull(quantite, "quantite");
        Objects.requireNonNull(conservation, "conservation");
        Objects.requireNonNull(emplacement, "emplacement");
        if ((produit.type() == TypeProduitCongele.DENREE) != quantite.unite().isPresent()) {
            throw new IllegalArgumentException("une denrée se congèle dans son unité, un surplus en portions");
        }
    }

    public LocalDate utiliserAuPlusTard() {
        return conservation.utiliserAuPlusTard();
    }

    /**
     * Contrôle un retrait du congélateur.
     *
     * @throws RetraitParInventaire si le produit est une denrée : son lot se consomme par les mouvements de l'inventaire
     * @throws ValidationEchouee    sur {@code quantite} si le retrait dépasse ce qui reste au congélateur
     */
    public void verifierRetrait(BigDecimal dejaRetire, BigDecimal retrait) {
        if (produit.type() == TypeProduitCongele.DENREE) {
            throw new RetraitParInventaire();
        }
        if (dejaRetire.add(retrait).compareTo(quantite.valeur()) > 0) {
            throw ValidationEchouee.surLeChamp("quantite", QUANTITE_DEPASSEE);
        }
    }
}
