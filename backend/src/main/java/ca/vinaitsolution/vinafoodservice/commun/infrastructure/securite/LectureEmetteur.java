package ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite;

import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.JWTParser;
import org.springframework.security.oauth2.jwt.BadJwtException;

import java.text.ParseException;
import java.util.Objects;

/** Émetteur annoncé par un jeton non vérifié : ne sert qu'à choisir le décodeur, qui vérifie ensuite signature et émetteur. */
final class LectureEmetteur {

    private LectureEmetteur() {
    }

    static String lire(String jeton) {
        try {
            JWTClaimsSet revendications = JWTParser.parse(jeton).getJWTClaimsSet();
            String emetteur = revendications == null ? null : revendications.getIssuer();
            return Objects.requireNonNullElse(emetteur, "");
        } catch (ParseException exception) {
            throw new BadJwtException("Jeton illisible", exception);
        }
    }
}
