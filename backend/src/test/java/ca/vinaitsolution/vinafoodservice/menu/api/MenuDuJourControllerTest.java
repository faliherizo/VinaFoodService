package ca.vinaitsolution.vinafoodservice.menu.api;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.cout.doublure.CoutJeuEssai;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDate;
import java.util.UUID;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Menu du jour du résident de bout en bout sur PostgreSQL réel (VF-42, ADR 0170) : cycle approuvé de 7 jours au site d'essai commencé
 * aujourd'hui, dîner (poulet à la crème, pouding) ; le lait des deux mets porte l'allergène « Lait » du catalogue désigné.
 */
class MenuDuJourControllerTest extends IntegrationPostgres {

    private static final String MENU_DU_JOUR = "/api/v1/menu/menu-du-jour";

    @Autowired
    private Horloge horloge;

    private CoutJeuEssai jeu;
    private String resident;
    private LocalDate aujourdhui;
    private final UUID diner = UUID.randomUUID();
    private final UUID laitier = UUID.randomUUID();

    @BeforeEach
    void preparerLeMenu() {
        jeu = new CoutJeuEssai(proprietaire()).preparer();
        aujourdhui = LocalDate.ofInstant(horloge.maintenant(), Jetons.FUSEAU_TENANT);
        resident = Jetons.porteur(jeu.locataire, "menu.consulter-jour");
        UUID typesRepas = catalogue("menu.types-repas");
        valeur(typesRepas, diner, "DINER", "Dîner");
        UUID allergenes = catalogue("catalogue.allergenes");
        valeur(allergenes, laitier, "LAIT", "Lait");
        proprietaire().sql("INSERT INTO catalogue.allergene_denree (locataire_id, denree_id, allergene_id, presence) "
                + "VALUES (:t, :d, :a, 'CONTIENT')").param("t", jeu.locataire).param("d", jeu.lait).param("a", laitier).update();
        UUID cycle = UUID.randomUUID();
        proprietaire().sql("""
                INSERT INTO menu.cycle_menus (locataire_id, id, site_id, nom, duree_jours, debut, etat, version, modifie_par, modifie_le,
                                              soumis_par, soumis_le, decide_par, decide_le)
                VALUES (:t, :id, :s, 'Cycle approuvé', 7, :debut, 'APPROUVE', 2, 'essai', now(), 'essai', now(), 'autre', now())
                """).param("t", jeu.locataire).param("id", cycle).param("s", jeu.site).param("debut", aujourdhui).update();
        proprietaire().sql("""
                INSERT INTO menu.repas_cycle (locataire_id, cycle_id, jour, type_repas_id, choix)
                VALUES (:t, :c, 1, :type, CAST(:choix AS uuid[]))
                """).param("t", jeu.locataire).param("c", cycle).param("type", diner)
                .param("choix", "{" + jeu.pouletCreme + "," + jeu.pouding + "}").update();
    }

    private UUID catalogue(String role) {
        UUID catalogue = UUID.randomUUID();
        proprietaire().sql("INSERT INTO referentiel.catalogue (locataire_id, id, code, libelles) VALUES (:t, :id, :code, "
                + "'{\"fr-CA\": \"Essai\"}'::jsonb)").param("t", jeu.locataire).param("id", catalogue).param("code", role.replace('.', '-'))
                .update();
        proprietaire().sql("INSERT INTO referentiel.designation_catalogue (locataire_id, role, catalogue_id) VALUES (:t, :r, :c)")
                .param("t", jeu.locataire).param("r", role).param("c", catalogue).update();
        return catalogue;
    }

    private void valeur(UUID catalogue, UUID id, String code, String libelle) {
        proprietaire().sql("INSERT INTO referentiel.valeur_catalogue (locataire_id, id, catalogue_id, code, libelles, ordre, effet_du) "
                        + "VALUES (:t, :id, :c, :code, jsonb_build_object('fr-CA', :l), 1, DATE '2020-01-01')")
                .param("t", jeu.locataire).param("id", id).param("c", catalogue).param("code", code).param("l", libelle).update();
    }

    private ResultActions lire(String parametres, String jeton) throws Exception {
        return mvc.perform(get(MENU_DU_JOUR + parametres).header(HttpHeaders.AUTHORIZATION, jeton));
    }

    @Test
    void doitPublierLeMenuApprouveDuJourAvecSesAllergenesEtRienDAutre() throws Exception {
        // Act
        ResultActions reponse = lire("?siteId=" + jeu.site, resident);

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$.site.id").value(jeu.site.toString()))
                .andExpect(jsonPath("$.sites[*].nom", hasItem("CAMP")))
                .andExpect(jsonPath("$.jour").value(aujourdhui.toString()))
                .andExpect(jsonPath("$.aujourdhui").value(aujourdhui.toString()))
                .andExpect(jsonPath("$.suivant").value(aujourdhui.plusDays(1).toString()))
                .andExpect(jsonPath("$.publie").value(true))
                .andExpect(jsonPath("$.repas", hasSize(1)))
                .andExpect(jsonPath("$.repas[0].libelles['fr-CA']").value("Dîner"))
                .andExpect(jsonPath("$.repas[0].mets[*].nom", hasItem("Poulet à la crème")))
                .andExpect(jsonPath("$.repas[0].mets[0].allergenes[0].libelles['fr-CA']").value("Lait"))
                .andExpect(jsonPath("$.repas[0].mets[0].allergenes[0].presence").value("CONTIENT"))
                .andExpect(jsonPath("$.cycleId").doesNotExist())
                .andExpect(jsonPath("$.repas[0].mets[0].cout").doesNotExist());
    }

    @Test
    void doitDireQueLeMenuDUnAutreSiteNEstPasPublie() throws Exception {
        // Act
        ResultActions reponse = lire("?siteId=" + jeu.autreSite + "&jour=" + aujourdhui.minusDays(7), resident);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.publie").value(false))
                .andExpect(jsonPath("$.precedent").value(nullValue()))
                .andExpect(jsonPath("$.repas", hasSize(0)));
    }

    @Test
    void doitRefuserUnJourHorsDeLaFenetre() throws Exception {
        // Act
        ResultActions reponse = lire("?siteId=" + jeu.site + "&jour=" + aujourdhui.plusDays(8), resident);

        // Assert
        reponse.andExpect(status().isBadRequest());
    }

    @Test
    void doitTaireUnSiteHorsPortee() throws Exception {
        // Arrange
        String limite = Jetons.porteurLimite(jeu.locataire, jeu.autreSite, "menu.consulter-jour");

        // Act
        ResultActions reponse = lire("?siteId=" + jeu.site, limite);

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void doitNeListerQueLesSitesDeLaPortee() throws Exception {
        // Arrange
        String limite = Jetons.porteurLimite(jeu.locataire, jeu.autreSite, "menu.consulter-jour");

        // Act
        ResultActions reponse = lire("", limite);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.sites[*].id", not(hasItem(jeu.site.toString()))));
    }

    @Test
    void doitTaireLeSiteDUnAutreTenant() throws Exception {
        // Arrange
        String ailleurs = Jetons.porteur(UUID.randomUUID(), "menu.consulter-jour");

        // Act
        ResultActions reponse = lire("?siteId=" + jeu.site, ailleurs);

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void doitRefuserSansLaPermissionDuMenuDuJour() throws Exception {
        // Arrange
        String lectrice = Jetons.porteur(jeu.locataire, "menu.lire", "traiteur.demander");

        // Act
        ResultActions reponse = lire("?siteId=" + jeu.site, lectrice);

        // Assert
        reponse.andExpect(status().isForbidden());
    }
}
