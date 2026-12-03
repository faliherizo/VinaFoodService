package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.port.CalculTotp;
import ca.vinaitsolution.vinafoodservice.identite.application.port.ChiffrementSecondFacteur;
import ca.vinaitsolution.vinafoodservice.identite.application.port.GenerateurCodeQr;
import ca.vinaitsolution.vinafoodservice.identite.application.port.GenerateurSecondFacteur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SecretChiffre;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SecretTotp;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;

import java.util.Base64;
import java.util.List;
import java.util.stream.IntStream;

/**
 * Doublure déterministe de la cryptographie du second facteur (suites de contrat) : « chiffrement » lisible lié au tenant et au
 * compte, code TOTP calculé du pas et du premier octet du secret, secret et codes de secours prévisibles, QR d'une rangée par octet.
 */
public final class CryptographieSecondFacteurFactice implements ChiffrementSecondFacteur, CalculTotp, GenerateurSecondFacteur,
        GenerateurCodeQr {

    private static final String ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
    private int secrets;

    @Override
    public SecretChiffre chiffrer(LocataireId locataire, UtilisateurId utilisateur, SecretTotp secret) {
        return new SecretChiffre(locataire.valeur() + ":" + utilisateur.valeur() + ":" + Base64.getEncoder().encodeToString(secret.reveler()));
    }

    @Override
    public SecretTotp dechiffrer(LocataireId locataire, UtilisateurId utilisateur, SecretChiffre chiffre) {
        String prefixe = locataire.valeur() + ":" + utilisateur.valeur() + ":";
        if (!chiffre.encode().startsWith(prefixe)) {
            throw new IllegalStateException("Secret chiffré pour un autre tenant ou un autre compte");
        }
        return new SecretTotp(Base64.getDecoder().decode(chiffre.encode().substring(prefixe.length())));
    }

    @Override
    public String code(SecretTotp secret, long pas) {
        return String.format("%06d", Math.floorMod(pas * 31 + secret.reveler()[0], 1_000_000));
    }

    @Override
    public SecretTotp secret() {
        byte[] octets = new byte[SecretTotp.OCTETS];
        octets[0] = (byte) ++secrets;
        return new SecretTotp(octets);
    }

    @Override
    public List<String> codesSecours(int nombre) {
        return IntStream.range(0, nombre).mapToObj(rang -> "AAAAAAAAAAAAAAA" + ALPHABET.charAt(rang % ALPHABET.length())).toList();
    }

    @Override
    public String empreinte(String codeSecours) {
        return "empreinte-" + Integer.toHexString(codeSecours.hashCode());
    }

    @Override
    public List<String> matrice(String texte) {
        return texte.chars().mapToObj(caractere -> Integer.toBinaryString(caractere)).toList();
    }
}
