package ca.vinaitsolution.vinafoodservice.organisation.application;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.InstallationLecture;
import ca.vinaitsolution.vinafoodservice.organisation.application.requete.LireInstallationRequete;
import ca.vinaitsolution.vinafoodservice.organisation.application.requete.gestionnaire.LireInstallationGestionnaire;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.InstallationVue;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.LieuStockageVue;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.RegionVue;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.InstallationId;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Lecture d'un site et de sa version, filtrée par la portée de lecture de l'utilisateur (VF-01d, ADR 0101). */
class LectureSiteTest {

    private static final LocalDate AUJOURDHUI = LocalDate.parse("2026-11-10");

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final InstallationVue site = new InstallationVue(UUID.randomUUID(), "CAMP", "Camp du lac",
            new InstallationVue.Periode(LocalDate.parse("2020-01-01"), Optional.empty()), true, Optional.empty(),
            new InstallationVue.Implantation(Optional.empty(), "America/Toronto", OptionalInt.empty()), 3);
    private final LireInstallationRequete requete = new LireInstallationRequete(locataire, new InstallationId(site.id()));

    @Test
    void doitRendreLeSiteEtSaVersionDansLaPorteeDeLecture() {
        // Arrange
        LireInstallationGestionnaire lecture = new LireInstallationGestionnaire(lecture(), horloge(),
                permission -> Optional.of(Set.of(site.id())));

        // Act
        Optional<InstallationVue> lu = lecture.traiter(requete);

        // Assert
        assertThat(lu).get().extracting(InstallationVue::version).isEqualTo(3L);
    }

    @Test
    void doitRendreIntrouvableUnSiteHorsDeLaPorteeDeLecture() {
        // Arrange
        PorteeUtilisateur aucunSite = permission -> Optional.of(Set.of());
        LireInstallationGestionnaire lecture = new LireInstallationGestionnaire(lecture(), horloge(), aucunSite);

        // Act
        Optional<InstallationVue> lu = lecture.traiter(requete);

        // Assert
        assertThat(lu).isEmpty();
    }

    private InstallationLecture lecture() {
        return new InstallationLecture() {
            @Override
            public List<InstallationVue> lister(LocataireId tenant, LocalDate aujourdhui) {
                return List.of(site);
            }

            @Override
            public Optional<InstallationVue> parIdentifiant(LocataireId tenant, InstallationId id, LocalDate aujourdhui) {
                return Optional.of(site).filter(vue -> tenant.equals(locataire) && aujourdhui.equals(AUJOURDHUI));
            }

            @Override
            public List<LieuStockageVue> lieuxStockage(LocataireId tenant, InstallationId installation) {
                return List.of();
            }

            @Override
            public List<RegionVue> regions(LocataireId tenant) {
                return List.of();
            }
        };
    }

    private static Horloge horloge() {
        return new Horloge() {
            @Override
            public Instant maintenant() {
                return AUJOURDHUI.atStartOfDay(ZoneId.of("UTC")).toInstant();
            }

            @Override
            public LocalDate aujourdhui() {
                return AUJOURDHUI;
            }
        };
    }
}
