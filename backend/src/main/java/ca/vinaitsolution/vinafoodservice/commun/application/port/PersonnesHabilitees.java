package ca.vinaitsolution.vinafoodservice.commun.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.PersonneHabiliteeVue;

import java.util.Optional;

/**
 * Port publié (VM-09, transfert du suivi) : comptes <strong>actifs</strong> du tenant à qui un rôle attribué (quelle qu'en soit la
 * portée d'installation, manuelle ou issue de l'annuaire) accorde une permission. Identifiant de compte en UUID textuel ; mal formé ou
 * inconnu : aucun.
 */
public interface PersonnesHabilitees {

    /** Par nom affiché puis identifiant. */
    Page<PersonneHabiliteeVue> detenant(LocataireId locataire, String permission, Pagination pagination);

    Optional<PersonneHabiliteeVue> parId(LocataireId locataire, String utilisateurId, String permission);
}
