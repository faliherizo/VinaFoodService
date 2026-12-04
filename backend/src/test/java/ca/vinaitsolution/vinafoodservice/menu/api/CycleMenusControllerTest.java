package ca.vinaitsolution.vinafoodservice.menu.api;

import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.UUID;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Cycles de menus, calage, journées d'exception et calendrier de bout en bout sur PostgreSQL réel (VF-07b, CA-6 à CA-12). */
class CycleMenusControllerTest extends IntegrationPostgres {

    private static final String CYCLES = "/api/v1/menu/cycles";
    private static final String CATALOGUES = "/api/v1/referentiels/catalogues";

    private final UUID locataire = UUID.randomUUID();
    private final String conseillere = Jetons.porteur(locataire, "menu.lire", "menu.ecrire", "prevision.lire", "prevision.ecrire",
            "organisation.lire", "organisation.administrer", "referentiel.lire", "referentiel.administrer");

    @Test
    void doitCreerUnCycleCaleEtEnIndiquerLEmplacement() throws Exception {
        // Arrange
        String camp = campAvecCedule();

        // Act
        ResultActions reponse = creerCycle(camp, 14, conseillere);

        // Assert
        reponse.andExpect(status().isCreated()).andExpect(header().string(HttpHeaders.LOCATION, startsWith(CYCLES + "/")));
    }

    @Test
    void doitRefuserUneDureeQuiNeCouvrePasLeSejour() throws Exception {
        // Arrange
        String camp = campAvecCedule();

        // Act
        ResultActions reponse = creerCycle(camp, 7, conseillere);

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].champ").value("dureeJours"))
                .andExpect(jsonPath("$.erreurs[0].code").value("menu.cycle.duree-inferieure-au-sejour"));
    }

    @Test
    void doitProposerUneDureeExpliqueeParLesCedules() throws Exception {
        // Arrange
        String camp = campAvecCedule();

        // Act
        ResultActions reponse = envoyer(get("/api/v1/menu/calage?siteId=" + camp + "&debut=2026-11-02"), conseillere);

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$.sejourLePlusLong").value(14))
                .andExpect(jsonPath("$.dureeProposee").value(14))
                .andExpect(jsonPath("$.regle").value("SEMAINE_COMPLETE"))
                .andExpect(jsonPath("$.rotations[0].nom").value("Équipe A"))
                .andExpect(jsonPath("$.rotations[0].joursAbsents").value(7));
    }

    @Test
    void doitListerLesJourneesThematiquesDuCatalogueDesigne() throws Exception {
        // Arrange
        String pates = journeeThematique();

        // Act
        ResultActions reponse = envoyer(get("/api/v1/menu/journees-thematiques"), conseillere);

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(pates))
                .andExpect(jsonPath("$[0].code").value("BAR_A_PATES"))
                .andExpect(jsonPath("$[0].estEnVigueur").value(true));
    }

    @Test
    void doitPrevoirUneJourneeDExceptionEtLaMontrerAuDetail() throws Exception {
        // Arrange
        String cycle = idCree(creerCycle(campAvecCedule(), 14, conseillere));
        String pates = journeeThematique();
        exception(cycle, 5, pates).andExpect(status().isNoContent());

        // Act
        ResultActions reponse = envoyer(get(CYCLES + "/" + cycle), conseillere);

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$.etat").value("BROUILLON"))
                .andExpect(jsonPath("$.exceptions[0].jour").value(5))
                .andExpect(jsonPath("$.exceptions[0].journeeThematiqueId").value(pates));
    }

    @Test
    void doitRefuserUneJourneeThematiqueInconnue() throws Exception {
        // Arrange
        String cycle = idCree(creerCycle(campAvecCedule(), 14, conseillere));

        // Act
        ResultActions reponse = exception(cycle, 5, UUID.randomUUID().toString());

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].code").value("menu.exception.journee-inconnue"));
    }

    @Test
    void doitRetirerUneJourneeDException() throws Exception {
        // Arrange
        String cycle = idCree(creerCycle(campAvecCedule(), 14, conseillere));
        exception(cycle, 5, journeeThematique()).andExpect(status().isNoContent());
        envoyer(delete(CYCLES + "/" + cycle + "/exceptions/5"), conseillere).andExpect(status().isNoContent());

        // Act
        ResultActions reponse = envoyer(get(CYCLES + "/" + cycle), conseillere);

        // Assert
        reponse.andExpect(jsonPath("$.exceptions", hasSize(0)));
    }

    @Test
    void doitDonnerLeCalendrierAvecLaJourneeDExceptionEtLesPresents() throws Exception {
        // Arrange
        String cycle = idCree(creerCycle(campAvecCedule(), 14, conseillere));
        String pates = journeeThematique();
        exception(cycle, 5, pates).andExpect(status().isNoContent());

        // Act
        ResultActions reponse = envoyer(get(CYCLES + "/" + cycle + "/calendrier?du=2026-11-06&au=2026-11-07"), conseillere);

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$.jours[*].jourCycle").value(contains(5, 6)))
                .andExpect(jsonPath("$.jours[1].journeeThematiqueId").value(nullValue()))
                .andExpect(jsonPath("$.jours[0].journeeThematiqueId").value(pates))
                .andExpect(jsonPath("$.jours[0].contingents[0].nom").value("Équipe A"))
                .andExpect(jsonPath("$.jours[0].effectifPrevu").value(120));
    }

    @Test
    void doitLaisserSansJourDuCycleLesDatesQuiLePrecedent() throws Exception {
        // Arrange
        String cycle = idCree(creerCycle(campAvecCedule(), 14, conseillere));

        // Act
        ResultActions reponse = envoyer(get(CYCLES + "/" + cycle + "/calendrier?du=2026-11-01&au=2026-11-01"), conseillere);

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$.jours[0].jourCycle").value(nullValue()))
                .andExpect(jsonPath("$.jours[0].effectifPrevu").value(0));
    }

    @Test
    void doitListerTousLesCyclesDuTenantSansFiltre() throws Exception {
        // Arrange
        creerCycle(campAvecCedule(), 14, conseillere).andExpect(status().isCreated());
        creerCycle(site("CHANTIER"), 7, conseillere).andExpect(status().isCreated());

        // Act
        ResultActions reponse = envoyer(get(CYCLES), conseillere);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.total").value(2));
    }

    @Test
    void doitListerLeSiteDemandeDansLaPortee() throws Exception {
        // Arrange
        String camp = campAvecCedule();
        creerCycle(camp, 14, conseillere).andExpect(status().isCreated());
        creerCycle(site("CHANTIER"), 7, conseillere).andExpect(status().isCreated());
        String duCamp = Jetons.porteurLimite(locataire, UUID.fromString(camp), "menu.lire");

        // Act
        ResultActions reponse = envoyer(get(CYCLES + "?siteId=" + camp), duCamp);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.elements[*].siteId").value(contains(camp)));
    }

    @Test
    void doitRefuserUnCalendrierDePlusDeSoixanteDeuxJours() throws Exception {
        // Arrange
        String cycle = idCree(creerCycle(campAvecCedule(), 14, conseillere));

        // Act
        ResultActions reponse = envoyer(get(CYCLES + "/" + cycle + "/calendrier?du=2026-11-02&au=2027-01-03"), conseillere);

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].code").value("menu.calendrier.periode-invalide"));
    }

    @Test
    void doitPaginerEtFiltrerLesCyclesParSite() throws Exception {
        // Arrange
        String camp = campAvecCedule();
        String chantier = site("CHANTIER");
        creerCycle(camp, 14, conseillere).andExpect(status().isCreated());
        creerCycle(camp, 21, conseillere).andExpect(status().isCreated());
        creerCycle(chantier, 7, conseillere).andExpect(status().isCreated());

        // Act
        ResultActions reponse = envoyer(get(CYCLES + "?siteId=" + camp + "&page=1&taille=1"), conseillere);

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$.elements", hasSize(1)))
                .andExpect(jsonPath("$.elements[0].siteId").value(camp))
                .andExpect(jsonPath("$.total").value(2));
    }

    @Test
    void doitNeListerQueLesCyclesDesSitesDeLaPortee() throws Exception {
        // Arrange
        String camp = campAvecCedule();
        String chantier = site("CHANTIER");
        creerCycle(camp, 14, conseillere).andExpect(status().isCreated());
        creerCycle(chantier, 7, conseillere).andExpect(status().isCreated());
        String duCamp = Jetons.porteurLimite(locataire, UUID.fromString(camp), "menu.lire");

        // Act
        ResultActions reponse = envoyer(get(CYCLES), duCamp);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.elements[*].siteId").value(contains(camp)));
    }

    @Test
    void doitNeRienListerPourUnSiteDemandeHorsDeLaPortee() throws Exception {
        // Arrange
        String camp = campAvecCedule();
        String chantier = site("CHANTIER");
        creerCycle(chantier, 7, conseillere).andExpect(status().isCreated());
        String duCamp = Jetons.porteurLimite(locataire, UUID.fromString(camp), "menu.lire");

        // Act
        ResultActions reponse = envoyer(get(CYCLES + "?siteId=" + chantier), duCamp);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.elements", hasSize(0)));
    }

    @Test
    void doitTraiterLeCycleDUnSiteHorsDeLaPorteeCommeIntrouvable() throws Exception {
        // Arrange
        String chantier = site("CHANTIER");
        String cycle = idCree(creerCycle(chantier, 7, conseillere));
        String duCamp = Jetons.porteurLimite(locataire, UUID.fromString(campAvecCedule()), "menu.lire");

        // Act
        ResultActions reponse = envoyer(get(CYCLES + "/" + cycle), duCamp);

        // Assert
        reponse.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("menu.cycle.introuvable"));
    }

    @Test
    void doitRendreIntrouvableLeCycleDUnAutreTenant() throws Exception {
        // Arrange
        String cycle = idCree(creerCycle(campAvecCedule(), 14, conseillere));

        // Act
        ResultActions reponse = envoyer(get(CYCLES + "/" + cycle), Jetons.porteur(UUID.randomUUID(), "menu.lire"));

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void doitRefuserLaCreationSansPermissionDEcrire() throws Exception {
        // Act
        ResultActions reponse = creerCycle(UUID.randomUUID().toString(), 14, Jetons.porteur(locataire, "menu.lire"));

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitRefuserLaLectureSansPermission() throws Exception {
        // Act
        ResultActions reponse = envoyer(get(CYCLES), Jetons.porteur(locataire, "prevision.lire"));

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    private String campAvecCedule() throws Exception {
        String camp = site("CAMP");
        String contingent = idCree(envoyer(post("/api/v1/prevision/contingents"), conseillere,
                "{\"nom\": \"Équipe A\", \"effectif\": 120}"));
        envoyer(post("/api/v1/prevision/contingents/" + contingent + "/cedules"), conseillere, "{\"siteId\": \"" + camp
                + "\", \"joursPresents\": 14, \"joursAbsents\": 7, \"premiereArrivee\": \"2026-11-02\"}")
                .andExpect(status().isCreated());
        return camp;
    }

    private String site(String code) throws Exception {
        return idCree(envoyer(post("/api/v1/installations"), conseillere, "{\"code\": \"" + code + "\", \"nom\": \"Site " + code
                + "\"}"));
    }

    private String journeeThematique() throws Exception {
        String catalogue = idCree(envoyer(post(CATALOGUES), conseillere,
                "{\"code\": \"journees-thematiques\", \"libelles\": {\"fr-CA\": \"Journées thématiques\"}}"));
        String pates = idCree(envoyer(post(CATALOGUES + "/" + catalogue + "/valeurs"), conseillere,
                "{\"code\": \"BAR_A_PATES\", \"libelles\": {\"fr-CA\": \"Bar à pâtes\"}, \"effetDu\": \"2026-01-01\"}"));
        envoyer(post("/api/v1/referentiels/designations"), conseillere, "{\"role\": \"menu.journees-thematiques\", \"catalogueId\": \""
                + catalogue + "\"}").andExpect(status().isNoContent());
        return pates;
    }

    private ResultActions creerCycle(String site, int duree, String jeton) throws Exception {
        return envoyer(post(CYCLES), jeton, "{\"siteId\": \"" + site + "\", \"nom\": \"Cycle d'hiver\", \"dureeJours\": " + duree
                + ", \"debut\": \"2026-11-02\"}");
    }

    private ResultActions exception(String cycle, int jour, String journee) throws Exception {
        return envoyer(put(CYCLES + "/" + cycle + "/exceptions/" + jour), conseillere, "{\"journeeThematiqueId\": \"" + journee + "\"}");
    }

    private ResultActions envoyer(MockHttpServletRequestBuilder requete, String jeton) throws Exception {
        return mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, jeton));
    }

    private ResultActions envoyer(MockHttpServletRequestBuilder requete, String jeton, String corps) throws Exception {
        return mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    private static String idCree(ResultActions reponse) throws Exception {
        return JsonPath.read(reponse.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");
    }
}
