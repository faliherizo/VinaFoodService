package ca.vinaitsolution.vinafoodservice.identite.infrastructure.aleatoire.adaptateur;

import ca.vinaitsolution.vinafoodservice.identite.application.port.GenerateurSecretScim;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SecretScim;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.util.Base64;

/** 256 bits imprévisibles ({@link SecureRandom}) en base64url sans remplissage : 43 caractères (ADR 0111). */
@Component
public class GenerateurSecretScimAdaptateur implements GenerateurSecretScim {

    static final int OCTETS = 32;

    private final SecureRandom aleatoire = new SecureRandom();

    @Override
    public SecretScim nouveau() {
        byte[] octets = new byte[OCTETS];
        aleatoire.nextBytes(octets);
        return new SecretScim(Base64.getUrlEncoder().withoutPadding().encodeToString(octets));
    }
}
