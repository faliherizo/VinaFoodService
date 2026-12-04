package ca.vinaitsolution.vinafoodservice.identite.application.port;

import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SecretScim;

/** Seule source des secrets SCIM (aléatoire cryptographique injecté, ADR 0111). */
public interface GenerateurSecretScim {

    SecretScim nouveau();
}
