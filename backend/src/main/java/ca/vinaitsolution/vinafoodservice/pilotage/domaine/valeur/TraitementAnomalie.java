package ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Traitement d'une anomalie (EF-63, ADR 0155), en ajout seul : prise en charge, justifiée ou exclue des calculs — ces deux dernières
 * avec un motif. Le dernier traitement d'une clé fait l'état de l'anomalie ; un traitement ne s'efface pas.
 */
public record TraitementAnomalie(UUID id, Cible cible, EtatAnomalie decision, Optional<String> motif, Acteur auteur, Instant le) {

    public static final String DECISION_INVALIDE = "pilotage.anomalie.decision-invalide";
    public static final String MOTIF_REQUIS = "pilotage.anomalie.motif-requis";
    public static final String MOTIF_TROP_LONG = "pilotage.anomalie.motif-trop-long";
    public static final int MOTIF_MAX = 500;

    /** Clé de l'anomalie traitée et son site. */
    public record Cible(String cle, UUID site) {

        public Cible {
            Objects.requireNonNull(cle, "cle");
            Objects.requireNonNull(site, "site");
        }
    }

    /** @throws ValidationEchouee si la décision est « à examiner », si une décision de clôture n'a pas de motif, si le motif est trop long */
    public TraitementAnomalie {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(cible, "cible");
        Objects.requireNonNull(decision, "decision");
        Objects.requireNonNull(auteur, "auteur");
        Objects.requireNonNull(le, "le");
        motif = Objects.requireNonNull(motif, "motif").map(String::strip).filter(texte -> !texte.isEmpty());
        if (decision == EtatAnomalie.A_EXAMINER) {
            throw ValidationEchouee.surLeChamp("decision", DECISION_INVALIDE);
        }
        if (decision.exigeMotif() && motif.isEmpty()) {
            throw ValidationEchouee.surLeChamp("motif", MOTIF_REQUIS);
        }
        if (motif.map(String::length).orElse(0) > MOTIF_MAX) {
            throw ValidationEchouee.surLeChamp("motif", MOTIF_TROP_LONG);
        }
    }
}
