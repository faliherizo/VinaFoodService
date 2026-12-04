package ca.vinaitsolution.vinafoodservice.identite.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.JetonScim;

import java.util.Optional;

/** Jeton SCIM du tenant (ADR 0111) : au plus un ; l'enregistrement d'un nouveau remplace l'ancien. */
public interface JetonScimRepository {

    Optional<JetonScim> charger(LocataireId locataire);

    void remplacer(JetonScim jeton);

    void retirer(LocataireId locataire);
}
