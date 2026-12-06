package ca.vinaitsolution.vinafoodservice.integration.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.application.critere.CriteresAvis;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.AvisResumeVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.EchangeVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.EnvoiBonVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.EtatEnvoi;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.FournisseurId;

import java.util.Optional;

/** Projections du journal des échanges, des envois de bons et des avis reçus, du plus récent au plus ancien. */
public interface EchangeLecture {

    Page<EchangeVue> echanges(LocataireId locataire, Optional<FournisseurId> fournisseur, Pagination pagination);

    Page<EnvoiBonVue> envois(LocataireId locataire, Optional<EtatEnvoi> etat, Pagination pagination);

    Page<AvisResumeVue> avis(LocataireId locataire, CriteresAvis criteres, Pagination pagination);
}
