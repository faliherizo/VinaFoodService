package ca.vinaitsolution.vinafoodservice.identite.application.port;

import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SecretTotp;

import java.util.List;

/** Aléatoire du second facteur : secret TOTP de 160 bits, codes de secours de 80 bits, et empreinte d'un code de secours. */
public interface GenerateurSecondFacteur {

    SecretTotp secret();

    /** Codes de secours : 16 caractères Base32 chacun, distincts. */
    List<String> codesSecours(int nombre);

    /** Empreinte stable (SHA-256 en production) d'un code de secours normalisé : seule conservée. */
    String empreinte(String codeSecours);
}
