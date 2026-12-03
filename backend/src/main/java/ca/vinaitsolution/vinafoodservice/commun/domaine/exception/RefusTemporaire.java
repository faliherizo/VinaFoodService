package ca.vinaitsolution.vinafoodservice.commun.domaine.exception;

import java.time.Duration;
import java.util.Objects;

/** Demande refusée pour un temps seulement : la réponse annonce quand réessayer ({@code Retry-After}). */
public abstract class RefusTemporaire extends ExceptionMetier {

    private final Duration reessayerDans;

    protected RefusTemporaire(String code, Duration reessayerDans) {
        super(code);
        this.reessayerDans = Objects.requireNonNull(reessayerDans, "reessayerDans");
    }

    /** Délai annoncé, en secondes entières, au moins une. */
    public long secondesAvantReprise() {
        return Math.max(1, (reessayerDans.toMillis() + 999) / 1000);
    }
}
