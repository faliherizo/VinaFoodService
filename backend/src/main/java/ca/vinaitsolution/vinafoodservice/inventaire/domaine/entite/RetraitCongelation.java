package ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.BornesQuantite;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.CongelationId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Ecriture;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

/** Sortie du congélateur d'une partie d'un surplus congelé (EF-44, traçabilité) : qui, quand, combien ; en ajout seul. */
public record RetraitCongelation(UUID id, CongelationId congelation, BigDecimal quantite, Ecriture ecriture) {

    /** @throws ValidationEchouee sur {@code quantite} nulle, négative ou hors des bornes */
    public RetraitCongelation {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(congelation, "congelation");
        Objects.requireNonNull(quantite, "quantite");
        Objects.requireNonNull(ecriture, "ecriture");
        if (quantite.signum() <= 0 || !BornesQuantite.dansLesBornes(quantite)) {
            throw ValidationEchouee.surLeChamp("quantite", BornesQuantite.QUANTITE_INVALIDE);
        }
    }
}
