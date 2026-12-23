package ca.vinaitsolution.vinafoodservice.pilotage.api;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAnomalie;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Anomalies de saisie et journal des saisies de bout en bout sur PostgreSQL réel (VF-31, EF-62, EF-63) : la saisie d'une présence
 * réelle est tracée dans la même transaction (ADR 0156) ; ses corrections répétées sont détectées à la lecture par le port publié de
 * l'audit (ADR 0155), traitées en ajout seul, réglées par les paramètres versionnés du tenant, et deviennent une alerte VF-14.
 */
class AnomaliesPilotageControllerTest extends IntegrationPostgres {

    private static final String ANOMALIES = "/api/v1/pilotage/anomalies";
    private static final String PARAMETRES = ANOMALIES + "/parametres";
    private static final String EXPORT = ANOMALIES + "/export.csv";
    private static final String SAISIES = "/api/v1/audit/saisies";
    private static final String CATALOGUES = "/api/v1/referentiels/catalogues";

    @Autowired
    private Horloge horloge;
    private final UUID locataire = UUID.randomUUID();
    private final String chef = Jetons.porteur(locataire, "prevision.lire", "prevision.ecrire", "prevision.presences.saisir",
            "organisation.lire", "organisation.administrer", "referentiel.lire", "referentiel.administrer", "production.lire",
            "pilotage.anomalies.lire", "pilotage.anomalies.traiter", "audit.saisies.lire");
    private final String pilote = Jetons.porteur(locataire, "pilotage.anomalies.configurer", "audit.saisies.lire",
            "audit.saisies.identifier");
    private String camp;
    private String diner;
    private LocalDate hier;

    @BeforeEach
    void saisirQuatreFoisLaMemePresence() throws Exception {
        hier = horloge.aujourdhui().minusDays(1);
        camp = idCree(envoyer(post("/api/v1/installations"), chef, "{\"code\": \"CAMP\", \"nom\": \"Camp Lac-Vert\"}"));
        diner = typeDesigne("DINER", "prevision.types-repas", "production.types-repas");
        for (int nombre : new int[] {143, 310, 145, 310}) {
            envoyer(put("/api/v1/prevision/presences-reelles"), chef, "{\"siteId\": \"" + camp + "\", \"jour\": \"" + hier
                    + "\", \"typeRepasId\": \"" + diner + "\", \"nombre\": " + nombre + "}").andExpect(status().isNoContent());
        }
    }

    @Test
    void doitSignalerLesCorrectionsRepeteesAvecLeursFacteursEtLAuteurReduitASonRole() throws Exception {
        // Act
        ResultActions reponse = envoyer(get(ANOMALIES), chef);

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$.aExaminer").value(1))
                .andExpect(jsonPath("$.indisponibles", hasSize(0)))
                .andExpect(jsonPath("$.sites[*].id", contains(camp)))
                .andExpect(jsonPath("$.anomalies.elements", hasSize(1)))
                .andExpect(jsonPath("$.anomalies.elements[0].type").value("CORRECTIONS_REPETEES"))
                .andExpect(jsonPath("$.anomalies.elements[0].etat").value("A_EXAMINER"))
                .andExpect(jsonPath("$.anomalies.elements[0].objet.nature").value("PRESENCE"))
                .andExpect(jsonPath("$.anomalies.elements[0].objet.nom").value("DINER"))
                .andExpect(jsonPath("$.anomalies.elements[0].objet.cle").value(camp + "|" + hier + "|" + diner))
                .andExpect(jsonPath("$.anomalies.elements[0].jour").value(hier.toString()))
                .andExpect(jsonPath("$.anomalies.elements[0].lien.ecran").value("PRESENCES"))
                .andExpect(jsonPath("$.anomalies.elements[0].faussees", hasItem("PREVISION_PRESENCES")))
                .andExpect(jsonPath("$.anomalies.elements[0].facteurs[?(@.code == 'CORRECTIONS')].valeur", contains("3")))
                .andExpect(jsonPath("$.anomalies.elements[0].facteurs[?(@.code == 'VALEURS')].valeur",
                        contains("143 → 310 → 145 → 310")))
                .andExpect(jsonPath("$.anomalies.elements[0].facteurs[?(@.code == 'ROLES_AUTEURS')].valeur", contains("Rôle de test")));
    }

    @Test
    void doitTracerChaqueSaisieEtReduireLAuteurASesRolesSansLaPermissionDIdentifier() throws Exception {
        // Act
        ResultActions reponse = envoyer(get(SAISIES).param("nature", "prevision.presence-reelle").param("siteId", camp).param("objet", " "),
                chef);

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(4))
                .andExpect(jsonPath("$.elements[0].valeur").value(310))
                .andExpect(jsonPath("$.elements[0].objet").value(camp + "|" + hier + "|" + diner))
                .andExpect(jsonPath("$.elements[0].jour").value(hier.toString()))
                .andExpect(jsonPath("$.elements[0].contenu['saisie.nombre']").value("310"))
                .andExpect(jsonPath("$.elements[0].auteur.nom").value(nullValue()))
                .andExpect(jsonPath("$.elements[0].auteur.roles", contains("Rôle de test")));
    }

    @Test
    void doitNommerLAuteurPourQuiPeutLIdentifier() throws Exception {
        // Act
        ResultActions reponse = envoyer(get(SAISIES).param("objet", camp + "|" + hier + "|" + diner).param("taille", "1"), pilote);

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(4))
                .andExpect(jsonPath("$.elements", hasSize(1)))
                .andExpect(jsonPath("$.elements[0].auteur.nom").isNotEmpty())
                .andExpect(jsonPath("$.elements[0].auteur.roles", hasSize(0)));
    }

    @Test
    void doitExporterEnCsvLesAnomaliesDeLaListeSansNommerLAuteurEtConsignerLExport() throws Exception {
        // Act
        ResultActions reponse = envoyer(get(EXPORT).param("siteId", camp).header(HttpHeaders.ACCEPT_LANGUAGE, "fr-CA"), chef);

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, "text/csv;charset=UTF-8"))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION,
                        containsString("anomalies-" + horloge.aujourdhui().minusDays(13) + ".csv")));
        String csv = reponse.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(csv).contains("Premier jour examiné;" + horloge.aujourdhui().minusDays(13), "Site;Camp Lac-Vert",
                        "Anomalies exportées;1", ";Corrections répétées;À examiner;Camp Lac-Vert;Présence réelle;DINER;" + hier,
                        "Valeurs successives : 143 → 310 → 145 → 310", "Rôles des auteurs : Rôle de test")
                .doesNotContain("test-");
        assertThat(proprietaire().sql("SELECT count(*) FROM identite.journal_acces WHERE locataire_id = :l AND nature = 'EXPORT_DONNEES' "
                + "AND detail = 'pilotage.anomalies-csv'").param("l", locataire).query(Long.class).single()).isEqualTo(1);
    }

    @Test
    void doitExporterLesSeulesAnomaliesDesSitesDeLaPorteeDUnUtilisateurDuMemeTenant() throws Exception {
        // Arrange
        String cafeteria = siteCorrigeQuatreFois("CAF", "Cafétéria Nord");
        String limite = Jetons.porteurLimite(locataire, UUID.fromString(cafeteria), "pilotage.anomalies.lire", "prevision.lire",
                "production.lire", "organisation.lire", "referentiel.lire");

        // Act
        ResultActions reponse = envoyer(get(EXPORT).header(HttpHeaders.ACCEPT_LANGUAGE, "fr-CA"), limite);

        // Assert
        reponse.andExpect(status().isOk());
        assertThat(reponse.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8))
                .contains("Anomalies exportées;1", ";Corrections répétées;À examiner;Cafétéria Nord;Présence réelle;DINER;" + hier)
                .doesNotContain("Camp Lac-Vert");
    }

    @Test
    void doitRefuserCommeLaListeLExportDUnSiteDuMemeTenantHorsDeLaPortee() throws Exception {
        // Arrange
        String cafeteria = siteCorrigeQuatreFois("CAF", "Cafétéria Nord");
        String limite = Jetons.porteurLimite(locataire, UUID.fromString(cafeteria), "pilotage.anomalies.lire", "prevision.lire",
                "production.lire", "organisation.lire", "referentiel.lire");

        // Act
        ResultActions reponse = envoyer(get(EXPORT).param("siteId", camp), limite);

        // Assert
        reponse.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("pilotage.site.introuvable"));
        assertThat(exportsConsignes(locataire)).isZero();
    }

    @Test
    void doitRefuserLaListeDesAnomaliesDUnSiteDuMemeTenantHorsDeLaPortee() throws Exception {
        // Arrange
        String cafeteria = siteCorrigeQuatreFois("CAF", "Cafétéria Nord");
        String limite = Jetons.porteurLimite(locataire, UUID.fromString(cafeteria), "pilotage.anomalies.lire", "prevision.lire",
                "production.lire", "organisation.lire", "referentiel.lire");

        // Act
        ResultActions reponse = envoyer(get(ANOMALIES).param("siteId", camp), limite);

        // Assert
        reponse.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("pilotage.site.introuvable"));
    }

    @Test
    void doitRefuserLExportDUnSiteDUnAutreTenantSansLeConsigner() throws Exception {
        // Arrange
        UUID autre = UUID.randomUUID();

        // Act
        ResultActions reponse = envoyer(get(EXPORT).param("siteId", camp), Jetons.porteur(autre, "pilotage.anomalies.lire"));

        // Assert
        reponse.andExpect(status().isNotFound());
        assertThat(exportsConsignes(autre)).isZero();
    }

    @Test
    void doitRefuserLExportDUnFiltreInvalideSansLeConsigner() throws Exception {
        // Act
        ResultActions reponse = envoyer(get(EXPORT).param("type", "METEO"), chef);

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].champ").value("type"));
        assertThat(exportsConsignes(locataire)).isZero();
    }

    @Test
    void doitRefuserLExportSansLaPermissionDeLireLesAnomaliesSansLeConsigner() throws Exception {
        // Act
        ResultActions reponse = envoyer(get(EXPORT), Jetons.porteur(locataire, "pilotage.lire"));

        // Assert
        reponse.andExpect(status().isForbidden());
        assertThat(exportsConsignes(locataire)).isZero();
    }

    /** Un second site du tenant, dont la présence d'hier au dîner est corrigée quatre fois. */
    private String siteCorrigeQuatreFois(String code, String nom) throws Exception {
        String site = idCree(envoyer(post("/api/v1/installations"), chef, "{\"code\": \"" + code + "\", \"nom\": \"" + nom + "\"}"));
        for (int nombre : new int[] {80, 120, 85, 120}) {
            envoyer(put("/api/v1/prevision/presences-reelles"), chef, "{\"siteId\": \"" + site + "\", \"jour\": \"" + hier
                    + "\", \"typeRepasId\": \"" + diner + "\", \"nombre\": " + nombre + "}").andExpect(status().isNoContent());
        }
        return site;
    }

    private long exportsConsignes(UUID tenant) {
        return proprietaire().sql("SELECT count(*) FROM identite.journal_acces WHERE locataire_id = :l AND nature = 'EXPORT_DONNEES'")
                .param("l", tenant).query(Long.class).single();
    }

    @Test
    void doitTraiterUneAnomalieEnAjoutSeulPuisLaFiltrerParEtat() throws Exception {
        // Arrange
        String cle = JsonPath.read(contenu(envoyer(get(ANOMALIES), chef)), "$.anomalies.elements[0].cle");
        traiter(cle, "PRISE_EN_CHARGE", null).andExpect(status().isNoContent());

        // Act
        ResultActions justifiee = traiter(cle, "JUSTIFIEE", "Arrivée imprévue d'une équipe de forage");

        // Assert
        justifiee.andExpect(status().isNoContent());
        envoyer(get(ANOMALIES), chef).andExpect(jsonPath("$.anomalies.total").value(0)).andExpect(jsonPath("$.aExaminer").value(0));
        envoyer(get(ANOMALIES).param("etat", "JUSTIFIEE").param("type", "CORRECTIONS_REPETEES").param("siteId", camp)
                .param("depuis", hier.toString()), chef).andExpect(jsonPath("$.anomalies.elements[0].etat").value("JUSTIFIEE"));
    }

    @Test
    void doitRefuserUnTraitementInvalideOuIntrouvable() throws Exception {
        // Act
        ResultActions sansMotif = traiter("CORRECTIONS_REPETEES:PRESENCE:x:y", "EXCLUE", null);

        // Assert
        sansMotif.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].code").value("pilotage.anomalie.motif-requis"));
        traiter("CORRECTIONS_REPETEES:PRESENCE:x:y", "PRISE_EN_CHARGE", null).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("pilotage.anomalie.introuvable"));
        envoyer(post(ANOMALIES + "/traitements"), chef, "{}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[*].champ", contains("cle", "siteId", "decision")));
        envoyer(get(ANOMALIES).param("depuis", horloge.aujourdhui().plusDays(1).toString()), chef).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].code").value("pilotage.anomalies.depuis-invalide"));
    }

    @Test
    void doitAlerterDUneAnomalieAExaminer() throws Exception {
        // Act
        ResultActions reponse = envoyer(get("/api/v1/pilotage/alertes").param("type", "ANOMALIE"), chef);

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$.alertes.total").value(1))
                .andExpect(jsonPath("$.alertes.elements[0].objet.nature").value("ANOMALIE"))
                .andExpect(jsonPath("$.alertes.elements[0].lien.ecran").value("ANOMALIES"))
                .andExpect(jsonPath("$.alertes.elements[0].facteurs[0].valeur").value("CORRECTIONS_REPETEES"));
    }

    @Test
    void doitLireEtRemplacerLesParametresSurLaVersionLuePuisNePlusDetecterUnTypeDesactive() throws Exception {
        // Arrange
        envoyer(get(PARAMETRES), pilote).andExpect(status().isOk()).andExpect(header().string(HttpHeaders.ETAG, "\"0\""))
                .andExpect(jsonPath("$.reglages", hasSize(TypeAnomalie.values().length)))
                .andExpect(jsonPath("$.reglages[0].seuil.unite").value("CORRECTIONS"))
                .andExpect(jsonPath("$.reglages[2].fenetre.unite").value("SANS_OBJET"));

        // Act
        ResultActions remplacement = remplacer("\"0\"", "{\"reglages\": [{\"type\": \"CORRECTIONS_REPETEES\", \"actif\": false, "
                + "\"seuil\": 3, \"fenetre\": 24}]}", pilote);

        // Assert
        remplacement.andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"1\""));
        envoyer(get(PARAMETRES), pilote).andExpect(jsonPath("$.version").value(1)).andExpect(jsonPath("$.reglages[0].actif").value(false));
        envoyer(get(ANOMALIES), chef).andExpect(jsonPath("$.anomalies.total").value(0));
    }

    @Test
    void doitRefuserUnRemplacementAveugleDepasseInvalideOuHorsPortee() throws Exception {
        // Arrange
        String vide = "{\"reglages\": []}";
        remplacer("\"0\"", vide, pilote).andExpect(status().isNoContent());

        // Act
        ResultActions depasse = remplacer("\"0\"", vide, pilote);

        // Assert
        depasse.andExpect(status().isConflict());
        mvc.perform(put(PARAMETRES).header(HttpHeaders.AUTHORIZATION, pilote).contentType(MediaType.APPLICATION_JSON).content(vide))
                .andExpect(status().isPreconditionRequired());
        remplacer("\"1\"", "{\"reglages\": [{\"type\": \"ECART_HORS_NORME\", \"actif\": true, \"seuil\": 5, \"fenetre\": 56}]}", pilote)
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("reglages[0].seuil"));
        remplacer("\"1\"", vide, Jetons.porteurLimite(locataire, UUID.fromString(camp), "pilotage.anomalies.configurer"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("pilotage.anomalies.hors-portee"));
    }

    @Test
    void doitRefuserSansPermissionEtIsolerLesTenants() throws Exception {
        // Act
        ResultActions sansPermission = envoyer(get(ANOMALIES), Jetons.porteur(locataire, "pilotage.lire"));

        // Assert
        sansPermission.andExpect(status().isForbidden());
        envoyer(get(SAISIES), Jetons.porteur(locataire, "pilotage.anomalies.lire")).andExpect(status().isForbidden());
        envoyer(get(PARAMETRES), chef).andExpect(status().isForbidden());
        String autre = Jetons.porteur(UUID.randomUUID(), "pilotage.anomalies.lire", "audit.saisies.lire", "prevision.lire");
        envoyer(get(ANOMALIES), autre).andExpect(status().isOk()).andExpect(jsonPath("$.anomalies.total").value(0));
        envoyer(get(ANOMALIES).param("siteId", camp), autre).andExpect(status().isNotFound());
        envoyer(get(SAISIES), autre).andExpect(status().isOk()).andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void doitNeMontrerQueLesSaisiesDesSitesDeLaPortee() throws Exception {
        // Arrange
        String limite = Jetons.porteurLimite(locataire, UUID.randomUUID(), "audit.saisies.lire");

        // Act
        ResultActions reponse = envoyer(get(SAISIES), limite);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.total").value(0));
        envoyer(get(SAISIES).param("debut", "2026-12-05").param("fin", "2026-12-01"), chef).andExpect(status().isBadRequest());
    }

    private ResultActions traiter(String cle, String decision, String motif) throws Exception {
        return envoyer(post(ANOMALIES + "/traitements"), chef, "{\"cle\": \"" + cle + "\", \"siteId\": \"" + camp + "\", \"decision\": \""
                + decision + "\"" + (motif == null ? "" : ", \"motif\": \"" + motif + "\"") + "}");
    }

    private ResultActions remplacer(String version, String corps, String jeton) throws Exception {
        return mvc.perform(put(PARAMETRES).header(HttpHeaders.AUTHORIZATION, jeton).header(HttpHeaders.IF_MATCH, version)
                .contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    /** Catalogue d'une seule valeur en vigueur, désigné pour les rôles (prévision et production) ; rend l'identifiant de la valeur. */
    private String typeDesigne(String code, String... roles) throws Exception {
        String catalogue = idCree(envoyer(post(CATALOGUES), chef, "{\"code\": \"types-repas\", \"libelles\": {\"fr-CA\": \"Types\"}}"));
        String valeur = idCree(envoyer(post(CATALOGUES + "/" + catalogue + "/valeurs"), chef, "{\"code\": \"" + code
                + "\", \"libelles\": {\"fr-CA\": \"" + code + "\"}, \"effetDu\": \"2026-01-01\"}"));
        for (String role : roles) {
            envoyer(post("/api/v1/referentiels/designations"), chef, "{\"role\": \"" + role + "\", \"catalogueId\": \""
                    + catalogue + "\"}").andExpect(status().isNoContent());
        }
        return valeur;
    }

    private ResultActions envoyer(MockHttpServletRequestBuilder requete, String jeton) throws Exception {
        return mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, jeton));
    }

    private ResultActions envoyer(MockHttpServletRequestBuilder requete, String jeton, String corps) throws Exception {
        return mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    private static String contenu(ResultActions reponse) throws Exception {
        return reponse.andReturn().getResponse().getContentAsString();
    }

    private static String idCree(ResultActions reponse) throws Exception {
        return JsonPath.read(reponse.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");
    }
}
