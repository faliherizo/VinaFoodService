package ca.vinaitsolution.vinafoodservice.inventaire.application.validator;

import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.AjusterInventaireCommande;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.DenreesInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.ReferencesInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.DenreeInventaireVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.BornesQuantite;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Motif;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.MotifId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.RoleReference;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.Set;

/** Valide un ajustement (VF-11, CA-5) et rapporte toutes les erreurs à la fois, une par champ. */
public class AjustementValidation {

    public static final String DENREE_INCONNUE = "inventaire.denree.inconnue";
    public static final String MOTIF_INCONNU = "inventaire.motif.inconnu";

    private final DenreesInventaire denrees;
    private final ReferencesInventaire references;

    public AjustementValidation(DenreesInventaire denrees, ReferencesInventaire references) {
        this.denrees = denrees;
        this.references = references;
    }

    /** @throws ValidationEchouee sur {@code denreeId}, {@code quantite}, {@code uniteId}, {@code motifId} et {@code commentaire} */
    public AjustementValidee valider(LocataireId locataire, AjusterInventaireCommande.Saisie saisie) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<DenreeInventaireVue> denree = saisie.denree()
                .flatMap(id -> Optional.ofNullable(denrees.denrees(locataire, Set.of(id)).get(id)))
                .filter(DenreeInventaireVue::estActive);
        if (denree.isEmpty()) {
            erreurs.ajouter("denreeId", DENREE_INCONNUE);
        }
        Optional<BigDecimal> quantite = QuantiteValidation.enUnitePrincipale(denree, saisie.quantite(), BornesQuantite::estAjustement,
                erreurs);
        Optional<MotifId> motifId = saisie.motif().filter(id -> estEnVigueur(locataire, id));
        if (motifId.isEmpty()) {
            erreurs.ajouter("motifId", MOTIF_INCONNU);
        }
        if (saisie.commentaire().map(String::strip).map(String::length).orElse(0) > Motif.COMMENTAIRE_MAX) {
            erreurs.ajouter("commentaire", Motif.COMMENTAIRE_TROP_LONG);
        }
        erreurs.verifier();
        return new AjustementValidee(denree.orElseThrow(), quantite.orElseThrow(), new Motif(motifId.orElseThrow(), saisie.commentaire()));
    }

    private boolean estEnVigueur(LocataireId locataire, MotifId motif) {
        return references.valeurs(locataire, RoleReference.MOTIFS_AJUSTEMENT).stream()
                .anyMatch(valeur -> valeur.id().equals(motif.valeur()) && valeur.estEnVigueur());
    }
}
