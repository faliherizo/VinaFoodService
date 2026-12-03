package ca.vinaitsolution.vinafoodservice.identite.api.dto;

import java.time.Instant;

/** Jeton d'accès de la session ouverte et son expiration. */
public record SessionDemonstrationReponse(String jeton, Instant expireLe) {

    @Override
    public String toString() {
        return "SessionDemonstrationReponse[expireLe=" + expireLe + "]";
    }
}
