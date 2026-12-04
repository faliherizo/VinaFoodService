package ca.vinaitsolution.vinafoodservice.organisation.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.InstallationVue;

import java.util.List;
import java.util.Optional;

/** Port publié aux autres modules : les sites du tenant, leur état d'activité évalué aujourd'hui. */
public interface RepertoireInstallations {

    /** Vide si l'identifiant (UUID textuel) ne désigne aucun site du tenant. */
    Optional<InstallationVue> installation(LocataireId locataire, String installationId);

    /** Sites du tenant, par code (référentiel borné à 200). */
    List<InstallationVue> installations(LocataireId locataire);
}
