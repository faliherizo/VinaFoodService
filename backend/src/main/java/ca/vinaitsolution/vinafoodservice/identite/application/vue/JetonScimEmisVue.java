package ca.vinaitsolution.vinafoodservice.identite.application.vue;

import java.time.Instant;

/** Jeton SCIM qui vient d'être émis : rendu une seule fois, à copier dans le répertoire du client (ADR 0111). */
public record JetonScimEmisVue(String jeton, Instant emisLe) {

    @Override
    public String toString() {
        return "JetonScimEmisVue[jeton=***, emisLe=" + emisLe + "]";
    }
}
