package ca.vinaitsolution.vinafoodservice.identite.application.port;

import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SecretTotp;

/** Code TOTP à 6 chiffres d'un pas de 30 s (RFC 6238, HMAC-SHA-1, troncature dynamique RFC 4226). */
public interface CalculTotp {

    String code(SecretTotp secret, long pas);
}
