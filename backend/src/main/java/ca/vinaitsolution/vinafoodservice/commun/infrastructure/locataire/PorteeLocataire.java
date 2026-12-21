package ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/**
 * Défense en profondeur (ADR 0004) : chaque transaction déclare son tenant à la base, dont les règles d'isolation ne montrent et
 * n'acceptent que les lignes de ce tenant. Le mécanisme est propre à chaque SGBD (ADR 0189) ; le contrat ne l'est pas : la portée
 * vaut pour la seule transaction en cours, rien ne fuit vers la requête suivante qui réutilise la connexion, et oublier l'appel
 * échoue fermé (aucune ligne visible).
 */
public interface PorteeLocataire {

    /** @throws IllegalStateException hors transaction */
    void appliquer(LocataireId locataire);
}
