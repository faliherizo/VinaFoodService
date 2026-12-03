package ca.vinaitsolution.vinafoodservice.identite.infrastructure.proprietes;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Base64;

/**
 * Clé maîtresse (256 bits, Base64) du chiffrement des secrets TOTP (ADR 0045), fournie par le coffre
 * ({@code VINAFOOD_SECOND_FACTEUR_CLE}) ; jamais dans le dépôt hors des valeurs de développement du profil local et des tests.
 * Absente ou mal formée : l'API refuse de démarrer.
 */
@ConfigurationProperties("vinafood.second-facteur")
public record ProprietesSecondFacteur(String cleMaitresse) {

    static final int OCTETS = 32;

    public ProprietesSecondFacteur {
        if (cleMaitresse == null || cleMaitresse.isBlank() || Base64.getDecoder().decode(cleMaitresse).length != OCTETS) {
            throw new IllegalArgumentException("vinafood.second-facteur.cle-maitresse doit contenir 32 octets encodés en Base64");
        }
    }

    public byte[] octets() {
        return Base64.getDecoder().decode(cleMaitresse);
    }

    @Override
    public String toString() {
        return "ProprietesSecondFacteur[cleMaitresse=***]";
    }
}
