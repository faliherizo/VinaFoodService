package ca.vinaitsolution.vinafoodservice.commun.infrastructure.proprietes;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Base64;

/**
 * Clés maîtresses (256 bits, Base64) de la plateforme : une pour le chiffrement, une pour l'empreinte. Chaque usage en dérive sa
 * propre clé par tenant (identifiants des personnes, ADR 0006 ; contenu des messages en quarantaine, ADR 0042) : un seul lieu de lecture
 * du secret. Fournies par le coffre de secrets en production ; jamais dans le dépôt hors des valeurs de développement du profil
 * local et des tests.
 */
@ConfigurationProperties("vinafood.chiffrement")
public record ProprietesChiffrement(String cleMaitresse, String cleEmpreinte) {

    static final int OCTETS = 32;

    public ProprietesChiffrement {
        verifier(cleMaitresse, "vinafood.chiffrement.cle-maitresse");
        verifier(cleEmpreinte, "vinafood.chiffrement.cle-empreinte");
    }

    public byte[] octetsCleMaitresse() {
        return Base64.getDecoder().decode(cleMaitresse);
    }

    public byte[] octetsCleEmpreinte() {
        return Base64.getDecoder().decode(cleEmpreinte);
    }

    private static void verifier(String cle, String propriete) {
        if (cle == null || Base64.getDecoder().decode(cle).length != OCTETS) {
            throw new IllegalArgumentException(propriete + " doit contenir 32 octets encodés en Base64");
        }
    }
}
