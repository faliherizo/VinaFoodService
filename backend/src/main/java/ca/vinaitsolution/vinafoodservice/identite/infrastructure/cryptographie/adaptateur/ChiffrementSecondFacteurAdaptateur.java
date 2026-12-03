package ca.vinaitsolution.vinafoodservice.identite.infrastructure.cryptographie.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.port.ChiffrementSecondFacteur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SecretChiffre;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SecretTotp;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;

import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import java.util.UUID;

/**
 * AES-256-GCM du secret TOTP (ASVS V2.8.2, ADR 0045) avec une clé propre à chaque tenant, dérivée (HKDF-SHA-256, RFC 5869) de la clé
 * maîtresse du coffre ({@code VINAFOOD_SECOND_FACTEUR_CLE}) ; vecteur de 96 bits aléatoire par chiffrement ; tenant et utilisateur en
 * données associées : un secret copié vers un autre tenant ou un autre compte échoue au déchiffrement.
 */
public class ChiffrementSecondFacteurAdaptateur implements ChiffrementSecondFacteur {

    static final String CONTEXTE = "vinafood/second-facteur/secret/v1";
    static final int OCTETS_CLE = 32;
    private static final String HMAC = "HmacSHA256";
    private static final String AES_GCM = "AES/GCM/NoPadding";
    private static final int OCTETS_VECTEUR = 12;
    private static final int BITS_ETIQUETTE = 128;

    private final byte[] cleMaitresse;
    private final SecureRandom aleatoire = new SecureRandom();

    public ChiffrementSecondFacteurAdaptateur(byte[] cleMaitresse) {
        if (cleMaitresse == null || cleMaitresse.length != OCTETS_CLE) {
            throw new IllegalArgumentException("La clé maîtresse du second facteur compte " + OCTETS_CLE + " octets");
        }
        this.cleMaitresse = cleMaitresse.clone();
    }

    @Override
    public SecretChiffre chiffrer(LocataireId locataire, UtilisateurId utilisateur, SecretTotp secret) {
        byte[] vecteur = new byte[OCTETS_VECTEUR];
        aleatoire.nextBytes(vecteur);
        byte[] chiffre = executer(Cipher.ENCRYPT_MODE, new Titulaire(locataire, utilisateur), vecteur, secret.reveler());
        return new SecretChiffre(Base64.getEncoder().encodeToString(
                ByteBuffer.allocate(vecteur.length + chiffre.length).put(vecteur).put(chiffre).array()));
    }

    @Override
    public SecretTotp dechiffrer(LocataireId locataire, UtilisateurId utilisateur, SecretChiffre chiffre) {
        byte[] octets = Base64.getDecoder().decode(chiffre.encode());
        if (octets.length <= OCTETS_VECTEUR) {
            throw new IllegalStateException("Secret du second facteur illisible");
        }
        return new SecretTotp(executer(Cipher.DECRYPT_MODE, new Titulaire(locataire, utilisateur), Arrays.copyOfRange(octets, 0, OCTETS_VECTEUR),
                Arrays.copyOfRange(octets, OCTETS_VECTEUR, octets.length)));
    }

    /** Tenant et compte du secret : données associées, et tenant de la clé dérivée. */
    private record Titulaire(LocataireId locataire, UtilisateurId utilisateur) {
    }

    private byte[] executer(int mode, Titulaire titulaire, byte[] vecteur, byte[] donnees) {
        try {
            Cipher chiffreur = Cipher.getInstance(AES_GCM);
            chiffreur.init(mode, new SecretKeySpec(deriver(titulaire.locataire()), "AES"), new GCMParameterSpec(BITS_ETIQUETTE, vecteur));
            chiffreur.updateAAD(ByteBuffer.allocate(Long.BYTES * 4).put(octets(titulaire.locataire().valeur())).put(octets(titulaire.utilisateur().valeur()))
                    .array());
            return chiffreur.doFinal(donnees);
        } catch (GeneralSecurityException echec) {
            throw new IllegalStateException("Échec cryptographique sur un secret du second facteur", echec);
        }
    }

    /** HKDF-SHA-256 : extraction avec le tenant pour sel, expansion avec le contexte d'usage. */
    private byte[] deriver(LocataireId locataire) throws GeneralSecurityException {
        byte[] pseudoAleatoire = hmac(octets(locataire.valeur()), cleMaitresse);
        return hmac(pseudoAleatoire, (CONTEXTE + '\u0001').getBytes(StandardCharsets.UTF_8));
    }

    private static byte[] hmac(byte[] cle, byte[] message) throws GeneralSecurityException {
        Mac mac = Mac.getInstance(HMAC);
        mac.init(new SecretKeySpec(cle, HMAC));
        return mac.doFinal(message);
    }

    private static byte[] octets(UUID uuid) {
        return ByteBuffer.allocate(Long.BYTES * 2).putLong(uuid.getMostSignificantBits()).putLong(uuid.getLeastSignificantBits()).array();
    }
}
