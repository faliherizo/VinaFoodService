package ca.vinaitsolution.vinafoodservice.organisation.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.InstallationVue;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.UniteVue;

import java.util.List;
import java.util.Optional;

/** Port publié aux autres modules : une installation du tenant, son état d'activité évalué aujourd'hui. */
public interface RepertoireInstallations {

    /** Vide si l'identifiant (UUID textuel) ne désigne aucune installation du tenant. */
    Optional<InstallationVue> installation(LocataireId locataire, String installationId);

    /** Unité de ce code dans l'installation (UUID textuel) du tenant ; vide si l'une ou l'autre est inconnue (ST-01). */
    Optional<UniteVue> unite(LocataireId locataire, String installationId, String codeUnite);

    /** Installations du tenant, par code (référentiel borné à 200) ; choix des filtres d'un tableau (VM-14). */
    List<InstallationVue> installations(LocataireId locataire);

    /** Unités de toutes les installations du tenant, par installation puis code (VM-14). */
    List<UniteVue> unites(LocataireId locataire);
}
