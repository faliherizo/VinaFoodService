package ca.vinaitsolution.vinafoodservice.tarification.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ResumeQuarantaineVue;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.FournisseurId;

import java.util.Optional;
import java.util.Set;

/** Ce qui attend la conseillère : lignes en quarantaine, listes en examen et listes rejetées du tenant (trois comptes). */
public interface ResumeQuarantaine {

    /** Sur les seules listes des fournisseurs visibles (vide : tout le tenant, ADR 0139). */
    ResumeQuarantaineVue resume(LocataireId locataire, Optional<Set<FournisseurId>> visibles);
}
