package ca.vinaitsolution.vinafoodservice.identite.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SecretChiffre;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SecretTotp;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;

/**
 * Chiffrement au repos du secret TOTP (ASVS V2.8.2, ADR 0045) : AES-256-GCM, clé dérivée par tenant, tenant et utilisateur
 * authentifiés : un secret déplacé vers un autre tenant ou un autre compte ne se déchiffre pas.
 */
public interface ChiffrementSecondFacteur {

    SecretChiffre chiffrer(LocataireId locataire, UtilisateurId utilisateur, SecretTotp secret);

    /** @throws IllegalStateException si le secret n'a pas été chiffré pour ce tenant et cet utilisateur */
    SecretTotp dechiffrer(LocataireId locataire, UtilisateurId utilisateur, SecretChiffre chiffre);
}
