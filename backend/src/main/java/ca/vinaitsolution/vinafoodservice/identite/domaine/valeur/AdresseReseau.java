package ca.vinaitsolution.vinafoodservice.identite.domaine.valeur;

import java.net.InetAddress;
import java.util.Arrays;
import java.util.Optional;

/**
 * Adresse IP source d'une demande (IPv4 ou IPv6), telle que Tomcat l'établit derrière le répartiteur (ADR 0044). Lue comme un
 * littéral seulement ({@link InetAddress#ofLiteral}) : jamais de résolution de nom. Une adresse IPv4 transposée en IPv6
 * ({@code ::ffff:a.b.c.d}) vaut son adresse IPv4.
 */
public final class AdresseReseau {

    private final byte[] octets;
    private final String texte;

    private AdresseReseau(InetAddress adresse) {
        this.octets = adresse.getAddress();
        this.texte = adresse.getHostAddress();
    }

    /** Adresse de ce littéral ; rien s'il n'en est pas un (nom d'hôte, texte vide, forme inconnue). */
    public static Optional<AdresseReseau> lire(String litteral) {
        if (litteral == null || litteral.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(new AdresseReseau(InetAddress.ofLiteral(litteral.strip())));
        } catch (IllegalArgumentException illisible) {
            return Optional.empty();
        }
    }

    /** Octets de l'adresse (4 pour IPv4, 16 pour IPv6), copiés. */
    public byte[] octets() {
        return octets.clone();
    }

    public String texte() {
        return texte;
    }

    @Override
    public boolean equals(Object autre) {
        return autre instanceof AdresseReseau adresse && Arrays.equals(octets, adresse.octets);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(octets);
    }

    @Override
    public String toString() {
        return texte;
    }
}
