package ca.vinaitsolution.vinafoodservice.commun.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Optional;

/**
 * Code public d'un tenant (module locataire, ADR 0011) : celui du lien direct de connexion (MT-12, règle 7). Seul un tenant inscrit et
 * actif est rendu ; aucune autre donnée du registre n'est lue.
 */
public interface CodesLocataires {

    /** Tenant actif de ce code, sinon vide : inconnu et suspendu ne se distinguent pas. */
    Optional<LocataireId> actifParCode(String code);

    /** Code du tenant, s'il est inscrit. */
    Optional<String> codeDe(LocataireId locataire);
}
