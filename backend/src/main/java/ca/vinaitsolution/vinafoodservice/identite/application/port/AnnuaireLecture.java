package ca.vinaitsolution.vinafoodservice.identite.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.CorrespondanceGroupeVue;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.EntreeJournalAccesVue;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.PlageReseauVue;

/** Lectures paginées de l'administration de l'annuaire, des plages internes et du journal des accès. */
public interface AnnuaireLecture {

    Page<CorrespondanceGroupeVue> correspondances(LocataireId locataire, Pagination pagination);

    Page<PlageReseauVue> plages(LocataireId locataire, Pagination pagination);

    /** Du plus récent au plus ancien. */
    Page<EntreeJournalAccesVue> journal(LocataireId locataire, Pagination pagination);
}
