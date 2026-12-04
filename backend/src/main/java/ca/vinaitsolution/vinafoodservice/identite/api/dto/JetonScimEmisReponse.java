package ca.vinaitsolution.vinafoodservice.identite.api.dto;

import java.time.Instant;

/** Jeton SCIM émis, rendu une seule fois (ADR 0111). */
public record JetonScimEmisReponse(String jeton, Instant emisLe) {

    @Override
    public String toString() {
        return "JetonScimEmisReponse[jeton=***, emisLe=" + emisLe + "]";
    }
}
