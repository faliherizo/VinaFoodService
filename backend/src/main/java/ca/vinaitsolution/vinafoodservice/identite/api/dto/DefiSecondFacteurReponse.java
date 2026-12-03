package ca.vinaitsolution.vinafoodservice.identite.api.dto;

import java.time.Instant;

/** Second facteur exigé (202) : défi à renvoyer avec le code, et son échéance. Jamais dans {@code toString()}. */
public record DefiSecondFacteurReponse(String defi, Instant expireLe) {

    @Override
    public String toString() {
        return "DefiSecondFacteurReponse[defi=***]";
    }
}
