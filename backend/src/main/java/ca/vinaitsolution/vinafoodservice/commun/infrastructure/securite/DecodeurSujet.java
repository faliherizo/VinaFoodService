package ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite;

import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;

import java.util.Objects;

/**
 * Sujet de la plateforme lu dans une revendication configurable (ST-14, ADR 0026) : un fournisseur d'identité comme Keycloak met un
 * identifiant technique dans {@code sub} et l'identifiant de l'annuaire dans {@code preferred_username}. Le jeton décodé et validé
 * reçoit ce sujet dans {@code sub}, de sorte que tout le reste de la plateforme lit le même sujet ; revendication absente : refus.
 */
public class DecodeurSujet implements JwtDecoder {

    public static final String SUB = "sub";

    private final JwtDecoder delegue;
    private final String revendication;

    public DecodeurSujet(JwtDecoder delegue, String revendication) {
        this.delegue = Objects.requireNonNull(delegue, "delegue");
        this.revendication = Objects.requireNonNull(revendication, "revendication");
    }

    @Override
    public Jwt decode(String jeton) {
        Jwt decode = delegue.decode(jeton);
        if (SUB.equals(revendication)) {
            return decode;
        }
        String sujet = decode.getClaimAsString(revendication);
        if (sujet == null || sujet.isBlank()) {
            throw new BadJwtException("Sujet absent du jeton");
        }
        return Jwt.withTokenValue(decode.getTokenValue()).headers(entetes -> entetes.putAll(decode.getHeaders()))
                .claims(revendications -> {
                    revendications.putAll(decode.getClaims());
                    revendications.put(SUB, sujet);
                }).build();
    }
}
