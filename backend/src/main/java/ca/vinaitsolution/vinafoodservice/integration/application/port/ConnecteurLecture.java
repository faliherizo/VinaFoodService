package ca.vinaitsolution.vinafoodservice.integration.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ConnecteurVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.FournisseurId;

import java.util.Optional;

/** Projections des connecteurs du tenant et de leur santé (tableau de bord des connecteurs). */
public interface ConnecteurLecture {

    /** Connecteurs du plus récemment réglé au plus ancien. */
    Page<ConnecteurVue> connecteurs(LocataireId locataire, Pagination pagination);

    Optional<ConnecteurVue> connecteur(LocataireId locataire, FournisseurId fournisseur);
}
