package ca.vinaitsolution.vinafoodservice.menu.application;

import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.port.AllergenesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.port.MenusPublies;
import ca.vinaitsolution.vinafoodservice.menu.application.port.ReferencesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.MenuDuJourRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.MenuDuJourGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.service.CompositionMenuDuJour;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.AllergeneMenuVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.MenuDuJourVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.MenuPublieVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.SiteConsultableVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.doublure.BottinMenuFixe;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

/**
 * Menu du jour du résident sur doublures (VF-42, ADR 0170) : sites ouverts de la portée, jour au fuseau du site, menu approuvé par
 * repas dans l'ordre du référentiel, mets actifs avec type et allergènes, rien d'autre.
 */
class MenuDuJourApplicationTest {

    private static final ZoneId MONTREAL = ZoneId.of("America/Montreal");
    /** 19 décembre 2026, 3 h UTC : encore le 18 décembre à Montréal. */
    private static final Instant MAINTENANT = Instant.parse("2026-12-19T03:00:00Z");
    private static final LocalDate AUJOURDHUI = LocalDate.of(2026, 12, 18);
    private static final PorteeUtilisateur TOUT_LE_TENANT = permission -> Optional.empty();
    private static final UUID CAMP = UUID.fromString("00000000-0000-4000-8000-0000000000b1");
    private static final UUID CAFETERIA = UUID.fromString("00000000-0000-4000-8000-0000000000b2");
    private static final UUID FERME = UUID.fromString("00000000-0000-4000-8000-0000000000b3");
    private static final UUID LAIT = UUID.fromString("00000000-0000-4000-8000-0000000000f1");

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final BottinMenuFixe bottin = new BottinMenuFixe();
    private final Map<LocalDate, List<MenuPublieVue.Repas>> publies = new HashMap<>();
    private final Map<RecetteId, List<AllergeneMenuVue>> allergenes = new HashMap<>();
    private final List<String> sitesLus = new ArrayList<>();
    private final UUID dejeuner = bottin.reference(ReferencesMenu.Usage.TYPES_REPAS, "DEJEUNER", true);
    private final UUID diner = bottin.reference(ReferencesMenu.Usage.TYPES_REPAS, "DINER", true);
    private final UUID casserole = bottin.reference(ReferencesMenu.Usage.TYPES_PLAT, "CASSEROLE", true);
    private final RecetteId poulet = bottin.mets("Poulet à la crème", casserole);
    private final RecetteId crepes = bottin.mets("Crêpes", null);
    private final RecetteId retire = bottin.metsSansVersionActive();

    private final MenusPublies menus = (locataire, site, du, au) -> {
        sitesLus.add(site);
        return Optional.ofNullable(publies.get(du)).map(repas -> List.of(new MenuPublieVue(du, UUID.randomUUID(), 1, repas)))
                .orElse(List.of());
    };
    private final AllergenesMenu calcules = (locataire, recettes) -> {
        Map<RecetteId, List<AllergeneMenuVue>> lus = new HashMap<>();
        recettes.forEach(recette -> lus.put(recette, allergenes.getOrDefault(recette, List.of())));
        return lus;
    };

    private Optional<MenuDuJourVue> lire(PorteeUtilisateur portee, UUID site, LocalDate jour) {
        return new MenuDuJourGestionnaire(locataire -> List.of(new SiteConsultableVue(CAMP, "Camp", MONTREAL, true),
                new SiteConsultableVue(CAFETERIA, "Cafétéria", MONTREAL, true), new SiteConsultableVue(FERME, "Ancien camp", MONTREAL, false)),
                new CompositionMenuDuJour(menus, bottin, calcules, bottin), portee, new HorlogeReglable(MAINTENANT))
                .traiter(new MenuDuJourRequete(locataire, Optional.ofNullable(site), Optional.ofNullable(jour)));
    }

    @Test
    void doitLireLeMenuApprouveDuPremierSiteAujourdhuiAuFuseauDuSite() {
        // Arrange
        publies.put(AUJOURDHUI, List.of(new MenuPublieVue.Repas(diner, List.of(poulet.valeur(), retire.valeur())),
                new MenuPublieVue.Repas(dejeuner, List.of(crepes.valeur()))));
        allergenes.put(poulet, List.of(new AllergeneMenuVue(LAIT, Map.of("fr-CA", "Lait"), "CONTIENT")));

        // Act
        MenuDuJourVue vue = lire(TOUT_LE_TENANT, null, null).orElseThrow();

        // Assert
        assertThat(vue.sites()).extracting(MenuDuJourVue.SiteLu::nom).containsExactly("Cafétéria", "Camp");
        MenuDuJourVue.Lecture lecture = vue.lecture().orElseThrow();
        assertThat(lecture.site().id()).isEqualTo(CAFETERIA);
        assertThat(sitesLus).containsExactly(CAFETERIA.toString());
        assertThat(lecture.jours()).isEqualTo(new MenuDuJourVue.Jours(AUJOURDHUI, AUJOURDHUI, Optional.of(AUJOURDHUI.minusDays(1)),
                Optional.of(AUJOURDHUI.plusDays(1))));
        assertThat(lecture.publie()).isTrue();
        assertThat(lecture.repas()).extracting(MenuDuJourVue.RepasDuJour::typeRepasId).containsExactly(dejeuner, diner);
        assertThat(lecture.repas().getFirst().libelles()).containsEntry("fr-CA", "DEJEUNER");
        MenuDuJourVue.MetsDuJour mets = lecture.repas().getLast().mets().getFirst();
        assertThat(lecture.repas().getLast().mets()).hasSize(1);
        assertThat(mets.nom()).isEqualTo("Poulet à la crème");
        assertThat(mets.typePlat()).contains(new MenuDuJourVue.TypePlat(casserole, Map.of("fr-CA", "CASSEROLE")));
        assertThat(mets.allergenes()).extracting(AllergeneMenuVue::presence).containsExactly("CONTIENT");
        assertThat(lecture.repas().getFirst().mets().getFirst().typePlat()).isEmpty();
    }

    @Test
    void doitDireQueLeMenuNEstPasPublie() {
        // Arrange
        LocalDate demain = AUJOURDHUI.plusDays(1);

        // Act
        MenuDuJourVue.Lecture lecture = lire(TOUT_LE_TENANT, CAMP, demain).orElseThrow().lecture().orElseThrow();

        // Assert
        assertThat(lecture.site().id()).isEqualTo(CAMP);
        assertThat(lecture.jours().jour()).isEqualTo(demain);
        assertThat(lecture.publie()).isFalse();
        assertThat(lecture.repas()).isEmpty();
    }

    @Test
    void doitPublierUnMenuSansMetsActifSansLireLesAllergenes() {
        // Arrange
        publies.put(AUJOURDHUI, List.of(new MenuPublieVue.Repas(UUID.randomUUID(), List.of(retire.valeur()))));

        // Act
        MenuDuJourVue.Lecture lecture = lire(TOUT_LE_TENANT, CAFETERIA, null).orElseThrow().lecture().orElseThrow();

        // Assert
        assertThat(lecture.publie()).isTrue();
        assertThat(lecture.repas()).singleElement().satisfies(repas -> {
            assertThat(repas.libelles()).isEmpty();
            assertThat(repas.mets()).isEmpty();
        });
    }

    @Test
    void doitTaireUnSiteFermeHorsPorteeOuInconnu() {
        // Arrange
        PorteeUtilisateur cafeteriaSeule = permission -> Optional.of(Set.of(CAFETERIA));

        // Act
        List<Optional<MenuDuJourVue>> lus = List.of(lire(TOUT_LE_TENANT, FERME, null), lire(cafeteriaSeule, CAMP, null),
                lire(TOUT_LE_TENANT, UUID.randomUUID(), null));

        // Assert
        assertThat(lus).containsOnly(Optional.empty());
    }

    @Test
    void doitNeProposerQueLesSitesDeLaPortee() {
        // Arrange
        PorteeUtilisateur cafeteriaSeule = permission -> Optional.of(Set.of(CAFETERIA));

        // Act
        MenuDuJourVue vue = lire(cafeteriaSeule, null, null).orElseThrow();

        // Assert
        assertThat(vue.sites()).extracting(MenuDuJourVue.SiteLu::id).containsExactly(CAFETERIA);
    }

    @Test
    void doitRendreUnMenuSansSiteQuandAucunSiteNEstConsultable() {
        // Arrange
        PorteeUtilisateur aucunSite = permission -> Optional.of(Set.of());

        // Act
        MenuDuJourVue vue = lire(aucunSite, null, null).orElseThrow();

        // Assert
        assertThat(vue.sites()).isEmpty();
        assertThat(vue.lecture()).isEmpty();
        assertThat(sitesLus).isEmpty();
    }

    @Test
    void doitRefuserUnJourHorsDeLaFenetre() {
        // Arrange
        LocalDate lointain = AUJOURDHUI.plusDays(30);

        // Act
        Throwable echec = catchThrowable(() -> lire(TOUT_LE_TENANT, CAMP, lointain));

        // Assert
        assertThat(echec).isInstanceOf(ValidationEchouee.class);
        assertThat(sitesLus).isEmpty();
    }
}
