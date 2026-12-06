package ca.vinaitsolution.vinafoodservice.inventaire.application.validator;

import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.CompterCommande;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.DenreesInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.DenreeInventaireVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.BornesQuantite;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.Set;

/**
 * Valide un compte (VF-11, CA-7) : la denrée est connue — active, ou déjà à compter dans la prise (une denrée retirée garde son
 * stock) — et la quantité, positive ou nulle, se convertit dans son unité principale.
 */
public class ComptageValidation {

    private final DenreesInventaire denrees;

    public ComptageValidation(DenreesInventaire denrees) {
        this.denrees = denrees;
    }

    /** @throws ValidationEchouee sur {@code denreeId}, {@code quantite} et {@code uniteId} */
    public ComptageValidee valider(LocataireId locataire, CompterCommande.Saisie saisie, boolean estDansLaPrise) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<DenreeInventaireVue> denree = Optional.ofNullable(denrees.denrees(locataire, Set.of(saisie.denree())).get(saisie.denree()))
                .filter(connue -> connue.estActive() || estDansLaPrise);
        if (denree.isEmpty()) {
            erreurs.ajouter("denreeId", AjustementValidation.DENREE_INCONNUE);
        }
        Optional<BigDecimal> quantite = QuantiteValidation.enUnitePrincipale(denree, saisie.quantite(), BornesQuantite::estComptage,
                erreurs);
        erreurs.verifier();
        return new ComptageValidee(denree.orElseThrow(), quantite.orElseThrow());
    }
}
