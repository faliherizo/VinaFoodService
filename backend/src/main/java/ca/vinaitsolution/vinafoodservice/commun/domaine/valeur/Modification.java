package ca.vinaitsolution.vinafoodservice.commun.domaine.valeur;

import java.time.Instant;
import java.util.Objects;

/** Modification demandée par une personne, préparée sur la version qu'elle a lue (ADR 0040). */
public record Modification(VersionAgregat versionLue, Acteur auteur, Instant le) {

    public Modification {
        Objects.requireNonNull(versionLue, "versionLue");
        Objects.requireNonNull(auteur, "auteur");
        Objects.requireNonNull(le, "le");
    }
}
