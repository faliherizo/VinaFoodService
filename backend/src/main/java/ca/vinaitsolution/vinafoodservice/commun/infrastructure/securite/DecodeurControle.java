package ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite;

import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;

import java.util.Objects;

/**
 * Refus contrôlé (écart E-03) : quand les clés du fournisseur sont injoignables, le jeton n'est pas vérifiable, donc refusé (401)
 * comme un jeton invalide. Sans cette traduction, la panne d'un tiers devient une erreur 500 que tout anonyme peut répéter.
 */
public class DecodeurControle implements JwtDecoder {

    private final JwtDecoder delegue;

    public DecodeurControle(JwtDecoder delegue) {
        this.delegue = Objects.requireNonNull(delegue, "delegue");
    }

    @Override
    public Jwt decode(String jeton) {
        try {
            return delegue.decode(jeton);
        } catch (BadJwtException refus) {
            throw refus;
        } catch (JwtException panne) {
            throw new BadJwtException("Jeton non vérifiable", panne);
        }
    }
}
