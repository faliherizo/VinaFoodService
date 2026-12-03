package ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite;

import ca.vinaitsolution.vinafoodservice.commun.application.port.RegistreLocataires;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;

import java.util.Objects;

/** Tenant déduit puis vérifié inscrit et actif (ADR 0011), quel que soit le décodeur qui l'a établi. */
public class DecodeurLocataireActif implements JwtDecoder {

    private final JwtDecoder delegue;
    private final ValidateurLocataireActif actif;

    public DecodeurLocataireActif(JwtDecoder delegue, RegistreLocataires registre) {
        this.delegue = Objects.requireNonNull(delegue, "delegue");
        this.actif = new ValidateurLocataireActif(registre);
    }

    @Override
    public Jwt decode(String jeton) {
        Jwt decode = delegue.decode(jeton);
        if (actif.validate(decode).hasErrors()) {
            throw new BadJwtException(ValidateurLocataireActif.LOCATAIRE_INACTIF);
        }
        return decode;
    }
}
