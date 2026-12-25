package ca.vinaitsolution.vinafoodservice.menu.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.port.SitesMenu;
import ca.vinaitsolution.vinafoodservice.menu.doublure.SitesMenuContrat;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.organisation.adaptateur.SitesMenuAdaptateur;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.RepertoireInstallations;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.InstallationVue;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;

/** L'adaptateur vers le répertoire des installations respecte le contrat du port des sites (VF-07b, VF-90). */
class SitesMenuAdaptateurTest implements SitesMenuContrat {

    private static final Map<String, InstallationVue> INSTALLATIONS = Map.of(
            CAMP.toString(), installation(CAMP, Optional.of(CAMP_ELOIGNE.valeur())),
            SANS_TYPE.toString(), installation(SANS_TYPE, Optional.empty()));

    @Override
    public SitesMenu sites() {
        return new SitesMenuAdaptateur(new RepertoireInstallations() {
            @Override
            public Optional<InstallationVue> installation(LocataireId locataire, String installationId) {
                return LOCATAIRE.equals(locataire) ? Optional.ofNullable(INSTALLATIONS.get(installationId)) : Optional.empty();
            }

            @Override
            public List<InstallationVue> installations(LocataireId locataire) {
                return List.copyOf(INSTALLATIONS.values());
            }
        });
    }

    private static InstallationVue installation(UUID id, Optional<UUID> type) {
        return new InstallationVue(id, "CAMP", "Camp du lac", new InstallationVue.Periode(LocalDate.of(2026, 1, 1), Optional.empty()), true,
                type, new InstallationVue.Implantation(Optional.empty(), "America/Toronto", OptionalInt.empty()), 0);
    }
}
