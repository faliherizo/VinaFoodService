package ca.vinaitsolution.vinafoodservice.integration.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ChargementComptableVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ConnecteurComptableVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.CorrespondanceVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.EnvoiComptableVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.LigneRejeteeVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ChargementComptableId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.EtatEnvoi;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeCorrespondance;

import java.util.Optional;

/** Lectures de l'écran du connecteur financier (VF-27 ; ADR 0003) : réglage et santé, correspondances, envois, chargements, rejets. */
public interface ConnecteurComptableLecture {

    Optional<ConnecteurComptableVue> connecteur(LocataireId locataire);

    /** Correspondances par nature puis code. */
    Page<CorrespondanceVue> correspondances(LocataireId locataire, Optional<TypeCorrespondance> type, Pagination pagination);

    /** Envois du plus récent au plus ancien. */
    Page<EnvoiComptableVue> envois(LocataireId locataire, Optional<EtatEnvoi> etat, Pagination pagination);

    /** Chargements du plus récent au plus ancien. */
    Page<ChargementComptableVue> chargements(LocataireId locataire, Pagination pagination);

    /** Lignes en quarantaine d'un chargement, par rang ; vide si le chargement est inconnu dans le tenant. */
    Optional<Page<LigneRejeteeVue>> rejets(LocataireId locataire, ChargementComptableId chargement, Pagination pagination);
}
