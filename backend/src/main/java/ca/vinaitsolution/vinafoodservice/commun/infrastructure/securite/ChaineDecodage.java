package ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite;

import ca.vinaitsolution.vinafoodservice.commun.application.port.RegistreLocataires;
import org.springframework.security.oauth2.jwt.JwtDecoder;

import java.util.Objects;
import java.util.Set;

/**
 * Fin commune de la chaîne de décodage, en développement comme en production : le jeton d'une session locale (ADR 0039) est aiguillé
 * <b>avant</b> les fournisseurs des tenants (un fournisseur inscrit avec le même émetteur ne peut pas le capter) ; quel que soit le
 * décodeur, le tenant établi doit être inscrit et actif, et une panne de vérification devient un refus (401).
 */
public record ChaineDecodage(RegistreLocataires registre, DecodeurSessionLocale sessionLocale) {

    public ChaineDecodage {
        Objects.requireNonNull(registre, "registre");
        Objects.requireNonNull(sessionLocale, "sessionLocale");
    }

    public JwtDecoder completer(JwtDecoder autres) {
        JwtDecoder aiguillage = new DecodeurParEmetteur(Set.of(sessionLocale.emetteur()), sessionLocale, autres);
        return new DecodeurControle(new DecodeurLocataireActif(aiguillage, registre));
    }
}
