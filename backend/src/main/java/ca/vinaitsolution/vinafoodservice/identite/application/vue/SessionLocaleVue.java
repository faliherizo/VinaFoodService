package ca.vinaitsolution.vinafoodservice.identite.application.vue;

import java.time.Instant;

/** Session ouverte par compte local : jeton signé et son échéance. Le jeton n'apparaît jamais dans {@code toString()}. */
public record SessionLocaleVue(String jeton, Instant expireLe) {

    @Override
    public String toString() {
        return "SessionLocaleVue[jeton=***, expireLe=" + expireLe + "]";
    }
}
