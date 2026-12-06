package ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.Objects;
import java.util.Optional;

/** Motif d'un ajustement saisi (valeur du catalogue du tenant) et son commentaire facultatif, d'au plus 500 caractères. */
public record Motif(MotifId motif, Optional<String> commentaire) {

    public static final int COMMENTAIRE_MAX = 500;
    public static final String COMMENTAIRE_TROP_LONG = "inventaire.commentaire.trop-long";

    /** @throws ValidationEchouee sur {@code commentaire} au-delà de 500 caractères ; un commentaire blanc est absent */
    public Motif {
        Objects.requireNonNull(motif, "motif");
        commentaire = commentaire.map(String::strip).filter(texte -> !texte.isEmpty());
        if (commentaire.map(String::length).orElse(0) > COMMENTAIRE_MAX) {
            throw ValidationEchouee.surLeChamp("commentaire", COMMENTAIRE_TROP_LONG);
        }
    }
}
