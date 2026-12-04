package ca.vinaitsolution.vinafoodservice.organisation.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.InstallationVue;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.LieuStockageVue;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.RegionVue;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.InstallationId;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Projections de la structure du tenant (référentiels bornés à 200). */
public interface InstallationLecture {

    @ReferentielBorne
    List<InstallationVue> lister(LocataireId locataire, LocalDate aujourdhui);

    Optional<InstallationVue> parIdentifiant(LocataireId locataire, InstallationId id, LocalDate aujourdhui);

    @ReferentielBorne
    List<LieuStockageVue> lieuxStockage(LocataireId locataire, InstallationId installation);

    @ReferentielBorne
    List<RegionVue> regions(LocataireId locataire);
}
