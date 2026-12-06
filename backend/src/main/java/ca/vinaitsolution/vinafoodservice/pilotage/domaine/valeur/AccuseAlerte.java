package ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Accusé d'une alerte (EF-47), en ajout seul : vue, ou traitée avec un motif (mise en sourdine motivée). Le dernier accusé d'une clé
 * fait l'état de l'alerte ; un accusé ne s'efface pas.
 */
public record AccuseAlerte(UUID id, Cible cible, EtatAlerte etat, Optional<String> motif, Acteur auteur, Instant le) {

    public static final String ETAT_INVALIDE = "pilotage.alerte.etat-invalide";
    public static final String MOTIF_REQUIS = "pilotage.alerte.motif-requis";
    public static final String MOTIF_TROP_LONG = "pilotage.alerte.motif-trop-long";
    public static final int MOTIF_MAX = 500;

    /** Clé de l'alerte accusée et son site. */
    public record Cible(String cle, UUID site) {

        public Cible {
            Objects.requireNonNull(cle, "cle");
            Objects.requireNonNull(site, "site");
        }
    }

    /** @throws ValidationEchouee si l'état est « nouvelle », si une alerte traitée n'a pas de motif ou si le motif est trop long */
    public AccuseAlerte {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(cible, "cible");
        Objects.requireNonNull(etat, "etat");
        Objects.requireNonNull(auteur, "auteur");
        Objects.requireNonNull(le, "le");
        motif = Objects.requireNonNull(motif, "motif").map(String::strip).filter(texte -> !texte.isEmpty());
        if (etat == EtatAlerte.NOUVELLE) {
            throw ValidationEchouee.surLeChamp("etat", ETAT_INVALIDE);
        }
        if (etat == EtatAlerte.TRAITEE && motif.isEmpty()) {
            throw ValidationEchouee.surLeChamp("motif", MOTIF_REQUIS);
        }
        if (motif.map(String::length).orElse(0) > MOTIF_MAX) {
            throw ValidationEchouee.surLeChamp("motif", MOTIF_TROP_LONG);
        }
    }
}
