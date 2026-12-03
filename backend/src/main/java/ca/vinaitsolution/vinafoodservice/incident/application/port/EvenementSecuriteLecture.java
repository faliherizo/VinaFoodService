package ca.vinaitsolution.vinafoodservice.incident.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.incident.application.vue.EvenementSecuriteVue;

import java.util.Optional;

/** Registre des événements de sécurité du tenant, du plus récent au plus ancien ; fiche d'un événement. */
public interface EvenementSecuriteLecture {

    Page<EvenementSecuriteVue> lister(LocataireId locataire, Pagination pagination);

    Optional<EvenementSecuriteVue> lire(LocataireId locataire, String evenement);
}
