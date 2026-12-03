package ca.vinaitsolution.vinafoodservice.identite.api.dto;

import java.time.Instant;

/** Jeton de la session ouverte par compte local et son expiration. */
public record SessionLocaleReponse(String jeton, Instant expireLe) {

    @Override
    public String toString() {
        return "SessionLocaleReponse[expireLe=" + expireLe + "]";
    }
}
