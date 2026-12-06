package ca.vinaitsolution.vinafoodservice.integration.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Un code comptable d'une nature et l'identifiant interne qu'il désigne (VF-27) ; donnée du tenant (ADR 0005). */
public record Correspondance(TypeCorrespondance type, CodeExterne code, UUID interne) {

    public Correspondance {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(interne, "interne");
    }
}
