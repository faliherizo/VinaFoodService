package ca.vinaitsolution.vinafoodservice.pilotage.api;

import ca.vinaitsolution.vinafoodservice.cout.doublure.CoutJeuEssai;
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

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Rapports de coûts de bout en bout sur PostgreSQL réel (VF-24 ; EF-13 à EF-16) : production, coûts datés, prestataires, exports. */
class PilotageControllerTest extends IntegrationPostgres {

    private static final String RAPPORTS = "/api/v1/pilotage/rapports/couts";
    private static final String CATALOGUES = "/api/v1/referentiels/catalogues";

    /** Horloge de l'application (fuseau de la plateforme) : en UTC, le soir venu, « aujourd'hui » serait déjà le lendemain du rapport. */
    @Autowired
    private Clock horloge;
    private LocalDate aujourdhui;
    private LocalDate moisPrecedent;
    private CoutJeuEssai jeu;
    private String pilote;
    private String gerant;
    private String diner;

    @BeforeEach
    void preparer() throws Exception {
        aujourdhui = LocalDate.now(horloge);
        moisPrecedent = aujourdhui.minusMonths(1);
        jeu = new CoutJeuEssai(proprietaire()).preparer();
        pilote = Jetons.porteur(jeu.locataire, "pilotage.lire", "cout.lire", "referentiel.lire", "referentiel.administrer");
        gerant = Jetons.porteurLimite(jeu.locataire, jeu.site, "pilotage.lire", "cout.lire");
        diner = valeurDesignee("production.types-repas", "DINER");
        proprietaire().sql("UPDATE recette.version_recette SET activee_le = TIMESTAMPTZ '2026-01-01 00:00:00Z' WHERE locataire_id = :t"
                + " AND etat = 'ACTIVE'").param("t", jeu.locataire).update();
        servir(aujourdhui, jeu.pouletCreme, "Poulet à la crème", 50);
        servir(aujourdhui, jeu.pouding, "Pouding", 30);
        servir(moisPrecedent, jeu.pouletCreme, "Poulet à la crème", 40);
        servir(aujourdhui, UUID.randomUUID(), "=HYPERLINK(1)", 1);
        prestataire();
        perdre();
    }

    @Test
    void doitRendreLesSitesEtLesAxesOuverts() throws Exception {
        // Act
        ResultActions entier = envoyer(get("/api/v1/pilotage/references"), pilote);

        // Assert
        entier.andExpect(status().isOk())
                .andExpect(jsonPath("$.sites", hasSize(3)))
                .andExpect(jsonPath("$.organisationEntiere").value(true))
                .andExpect(jsonPath("$.axes", hasSize(9)))
                .andExpect(jsonPath("$.axesParRapport.PERTES").value(contains("RECETTE", "MENU", "SITE", "PRESTATAIRE", "ORGANISATION",
                        "CAUSE", "CATEGORIE")))
                .andExpect(jsonPath("$.rapports", hasSize(5)))
                .andExpect(jsonPath("$.axesParRapport.ACHATS").value(contains("RECETTE", "SITE", "PRESTATAIRE", "ORGANISATION",
                        "FOURNISSEUR", "FAMILLE")))
                .andExpect(jsonPath("$.axesParRapport.COUT_CONVIVE").value(contains("SITE", "PRESTATAIRE", "ORGANISATION")))
                .andExpect(jsonPath("$.periodicites", hasSize(5)));
        envoyer(get("/api/v1/pilotage/references"), gerant).andExpect(status().isOk())
                .andExpect(jsonPath("$.sites[*].id").value(contains(jeu.site.toString())))
                .andExpect(jsonPath("$.organisationEntiere").value(false))
                .andExpect(jsonPath("$.axes", hasSize(8)));
    }

    @Test
    void doitComparerDeuxPeriodesEtAttribuerLaVariation() throws Exception {
        // Act
        ResultActions reponse = envoyer(rapport("SERVI", "SITE").param("periodeB", aujourdhui.toString()), pilote);

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$.periodeA.debut").value(moisPrecedent.withDayOfMonth(1).toString()))
                .andExpect(jsonPath("$.lignes.elements", hasSize(1)))
                .andExpect(jsonPath("$.lignes.elements[0].libelle").value("CAMP"))
                .andExpect(jsonPath("$.lignes.elements[0].montantA").value(greaterThan(0.0)))
                .andExpect(jsonPath("$.lignes.elements[0].quantiteB").value(81))
                .andExpect(jsonPath("$.lignes.elements[0].attribution.prix").value(notNullValue()))
                .andExpect(jsonPath("$.total.cle").value(nullValue()))
                .andExpect(jsonPath("$.explication.methode").value("SEQUENTIELLE"))
                .andExpect(jsonPath("$.explication.metsNonChiffres").value(1));
    }

    @Test
    void doitConsoliderParMenuParPrestataireEtParRecette() throws Exception {
        // Act
        ResultActions menus = envoyer(rapport("SERVI", "MENU", aujourdhui), pilote);

        // Assert
        menus.andExpect(status().isOk()).andExpect(jsonPath("$.lignes.elements[0].libelle").value("DINER"));
        envoyer(rapport("SERVI", "PRESTATAIRE", aujourdhui), pilote).andExpect(status().isOk())
                .andExpect(jsonPath("$.lignes.elements[0].libelle").value("Services Boréal"));
        envoyer(rapport("SERVI", "RECETTE", aujourdhui).param("taille", "2"), gerant)
                .andExpect(status().isOk()).andExpect(jsonPath("$.lignes.total").value(3))
                .andExpect(jsonPath("$.lignes.elements", hasSize(2)));
        envoyer(rapport("PERTES", "ORGANISATION", aujourdhui), pilote).andExpect(status().isOk())
                .andExpect(jsonPath("$.total.montantA").value(12.0))
                .andExpect(jsonPath("$.total.attribution").value(nullValue()));
    }

    @Test
    void doitRendreLEvolutionDesDernieresPeriodes() throws Exception {
        // Act
        ResultActions reponse = envoyer(get(RAPPORTS + "/evolution").param("rapport", "SERVI").param("periodicite", "MENSUELLE")
                .param("nombre", "3"), pilote);

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$.points", hasSize(3)))
                .andExpect(jsonPath("$.points[2].debut").value(aujourdhui.withDayOfMonth(1).toString()))
                .andExpect(jsonPath("$.points[2].montant").value(greaterThan(0.0)));
        envoyer(get(RAPPORTS + "/evolution").param("rapport", "SERVI").param("periodicite", "MENSUELLE"), pilote)
                .andExpect(status().isOk()).andExpect(jsonPath("$.points", hasSize(6)));
    }

    @Test
    void doitExporterEnCsvSansFormuleEtEnPdf() throws Exception {
        // Act
        ResultActions csv = envoyer(get(RAPPORTS + "/export.csv").param("rapport", "SERVI").param("periodicite", "MENSUELLE")
                .param("periodeA", aujourdhui.toString()).param("axe", "RECETTE").header(HttpHeaders.ACCEPT_LANGUAGE, "en-CA"), pilote);

        // Assert
        String texte = csv.andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, containsString("rapport-couts-servi-")))
                .andExpect(content().contentTypeCompatibleWith("text/csv"))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(texte).contains("Amount A ($)", "'=HYPERLINK(1)", "Poulet à la crème", "Total");
        byte[] pdf = envoyer(get(RAPPORTS + "/export.pdf").param("rapport", "SERVI").param("periodicite", "MENSUELLE")
                .param("periodeA", aujourdhui.toString()).param("periodeB", aujourdhui.toString()).param("axe", "SITE"), pilote)
                .andExpect(status().isOk()).andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(new String(pdf, 0, 5, StandardCharsets.US_ASCII)).isEqualTo("%PDF-");
    }

    @Test
    void doitRefuserLesParametresInvalidesLaPorteeEtLAccesSansPermission() throws Exception {
        // Act
        ResultActions invalides = envoyer(get(RAPPORTS).param("rapport", "INCONNU").param("axe", "SITE"), pilote);

        // Assert
        invalides.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[*].champ").value(contains("rapport", "periodicite", "periodeA")));
        envoyer(rapport("SERVI", "SITE").param("siteId", jeu.autreSite.toString()), gerant).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("pilotage.site.introuvable"));
        envoyer(rapport("SERVI", "ORGANISATION"), gerant).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].code").value("pilotage.rapport.axe-hors-portee"));
        envoyer(rapport("SERVI", "SITE"), Jetons.porteur(jeu.locataire, "cout.lire")).andExpect(status().isForbidden());
        envoyer(get(RAPPORTS + "/evolution").param("rapport", "SERVI").param("periodicite", "MENSUELLE").param("nombre", "20"), pilote)
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("nombre"));
    }

    @Test
    void doitProduireLaValeurDInventaireDuSiteAuCoutMoyen() throws Exception {
        // Arrange
        stockConsomme();

        // Act
        ResultActions reponse = envoyer(rapport("VALEUR_INVENTAIRE", "SITE", aujourdhui), comptable());

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.rapport").value("VALEUR_INVENTAIRE"))
                .andExpect(jsonPath("$.total.montantA").value(60.0))
                .andExpect(jsonPath("$.total.coutUnitaireA").value(nullValue()));
    }

    @Test
    void doitDiviserLesDenreesConsommeesParLesPresencesReelles() throws Exception {
        // Arrange
        stockConsomme();
        proprietaire().sql("""
                INSERT INTO prevision.presence_reelle (locataire_id, id, site_id, jour, type_repas_id, nombre, saisie_par, saisie_le)
                VALUES (:t, gen_random_uuid(), :site, :jour, :type, 20, 'essai', now())
                """).param("t", jeu.locataire).param("site", jeu.site).param("jour", aujourdhui).param("type", UUID.fromString(diner))
                .update();

        // Act
        ResultActions reponse = envoyer(rapport("COUT_CONVIVE", "ORGANISATION", aujourdhui), comptable());

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.total.montantA").value(40.0))
                .andExpect(jsonPath("$.total.quantiteA").value(20))
                .andExpect(jsonPath("$.total.coutUnitaireA").value(2.0))
                .andExpect(jsonPath("$.explication.joursPresencesPrevues").value(notNullValue()));
    }

    @Test
    void doitNeRetenirAucunSiteSansLaLectureDeLInventaire() throws Exception {
        // Arrange
        stockConsomme();

        // Act
        ResultActions reponse = envoyer(rapport("VALEUR_INVENTAIRE", "SITE", aujourdhui), pilote);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.lignes.elements", hasSize(0)));
    }

    @Test
    void doitRefuserUnAxeQueLeRapportNAdmetPas() throws Exception {
        // Act
        ResultActions reponse = envoyer(rapport("ACHATS", "MENU"), comptable());

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("axe"))
                .andExpect(jsonPath("$.erreurs[0].code").value("pilotage.rapport.axe-inapplicable"));
    }

    @Test
    void doitConsoliderLesAchatsParFournisseur() throws Exception {
        // Act
        ResultActions reponse = envoyer(rapport("ACHATS", "FOURNISSEUR"), comptable());

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.rapport").value("ACHATS"))
                .andExpect(jsonPath("$.axe").value("FOURNISSEUR"));
    }

    @Test
    void doitConsoliderLesPertesParCauseDuTenantEtLesExporter() throws Exception {
        // Arrange
        String refus = valeurDesignee("production.causes-perte", "REFUS_USAGERS");
        perdre(UUID.fromString(refus), 3, "7.50");

        // Act
        ResultActions parCause = envoyer(rapport("PERTES", "CAUSE", aujourdhui), pilote);

        // Assert
        parCause.andExpect(status().isOk()).andExpect(jsonPath("$.axe").value("CAUSE"))
                .andExpect(jsonPath("$.lignes.elements[0].cle").value(refus))
                .andExpect(jsonPath("$.lignes.elements[0].libelle").value("REFUS_USAGERS"))
                .andExpect(jsonPath("$.lignes.elements[0].montantA").value(7.5))
                .andExpect(jsonPath("$.lignes.elements[1].libelle").value(nullValue()))
                .andExpect(jsonPath("$.total.montantA").value(19.5))
                .andExpect(jsonPath("$.explication.tranches").value(0));
    }

    @Test
    void doitExporterLesPertesParCategorie() throws Exception {
        // Act
        ResultActions csv = envoyer(get(RAPPORTS + "/export.csv").param("rapport", "PERTES").param("periodicite", "MENSUELLE")
                .param("periodeA", aujourdhui.toString()).param("axe", "CATEGORIE"), pilote);

        // Assert
        String texte = csv.andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(texte).contains("Catégorie de perte", "Sans catégorie", "Tranches de prestataire");
    }

    @Test
    void doitRefuserLaCauseAuxPortionsServies() throws Exception {
        // Act
        ResultActions reponse = envoyer(rapport("SERVI", "CAUSE", aujourdhui), pilote);

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("axe"))
                .andExpect(jsonPath("$.erreurs[0].code").value("pilotage.rapport.axe-inapplicable"));
    }

    @Test
    void doitAttribuerChaqueJourAuPrestataireQuiDessertLeSiteCeJourLa() throws Exception {
        // Arrange
        LocalDate debut = aujourdhui.minusMonths(2).withDayOfMonth(1);
        UUID nordique = changerDePrestataire(debut.plusDays(15));
        servir(debut.plusDays(2), jeu.pouletCreme, "Poulet à la crème", 3);
        servir(debut.plusDays(19), jeu.pouletCreme, "Poulet à la crème", 7);

        // Act
        ResultActions parPrestataire = envoyer(rapport("SERVI", "PRESTATAIRE", debut), pilote);

        // Assert
        parPrestataire.andExpect(status().isOk())
                .andExpect(jsonPath("$.lignes.elements[0].cle").value(nordique.toString()))
                .andExpect(jsonPath("$.lignes.elements[0].libelle").value("Nordique"))
                .andExpect(jsonPath("$.lignes.elements[0].quantiteA").value(7))
                .andExpect(jsonPath("$.lignes.elements[1].libelle").value("Services Boréal"))
                .andExpect(jsonPath("$.lignes.elements[1].quantiteA").value(3))
                .andExpect(jsonPath("$.total.quantiteA").value(10))
                .andExpect(jsonPath("$.explication.tranches").value(3));
    }

    @Test
    void doitNeMontrerAuPrestataireQueLesFaitsDesJoursOuIlDessertLeSite() throws Exception {
        // Arrange
        LocalDate debut = aujourdhui.minusMonths(2).withDayOfMonth(1);
        UUID nordique = changerDePrestataire(debut.plusDays(15));
        servir(debut.plusDays(2), jeu.pouletCreme, "Poulet à la crème", 3);
        servir(debut.plusDays(19), jeu.pouletCreme, "Poulet à la crème", 7);
        String duPrestataire = Jetons.porteurRattache(jeu.locataire, nordique, "pilotage.lire", "cout.lire");

        // Act
        ResultActions parRecette = envoyer(rapport("SERVI", "RECETTE", debut), duPrestataire);

        // Assert
        parRecette.andExpect(status().isOk())
                .andExpect(jsonPath("$.lignes.elements", hasSize(1)))
                .andExpect(jsonPath("$.lignes.elements[0].quantiteA").value(7))
                .andExpect(jsonPath("$.total.quantiteA").value(7));
    }

    private UUID changerDePrestataire(LocalDate jour) {
        UUID nordique = UUID.randomUUID();
        proprietaire().sql("UPDATE organisation.affectation_site SET fin = :jour WHERE locataire_id = :t AND installation_id = :s")
                .param("jour", jour).param("t", jeu.locataire).param("s", jeu.site).update();
        proprietaire().sql("INSERT INTO organisation.partenaire (locataire_id, id, nature, code, nom) VALUES (:t, :id, 'PRESTATAIRE', "
                + "'NORDIQUE', 'Nordique')").param("t", jeu.locataire).param("id", nordique).update();
        proprietaire().sql("INSERT INTO organisation.affectation_site (locataire_id, id, partenaire_id, installation_id, debut) VALUES "
                + "(:t, gen_random_uuid(), :p, :s, :jour)").param("t", jeu.locataire).param("p", nordique).param("s", jeu.site)
                .param("jour", jour).update();
        return nordique;
    }

    private String comptable() {
        return Jetons.porteur(jeu.locataire, "pilotage.lire", "cout.lire", "inventaire.lire", "approvisionnement.lire");
    }

    private void stockConsomme() {
        mouvement("ENTREE", "100", Duration.ofDays(40));
        mouvement("SORTIE_PRODUCTION", "-40", Duration.ofSeconds(1));
    }

    private void mouvement(String nature, String valeur, Duration avant) {
        proprietaire().sql("""
                INSERT INTO inventaire.mouvement (locataire_id, id, site_id, denree_id, nature, quantite, unite_id, cout_unitaire, valeur,
                                                  auteur, survenu_le)
                VALUES (:t, gen_random_uuid(), :site, gen_random_uuid(), :nature, :quantite, gen_random_uuid(), 1, :valeur, 'essai', :le)
                """).param("t", jeu.locataire).param("site", jeu.site).param("nature", nature)
                .param("quantite", valeur.startsWith("-") ? -1 : 1).param("valeur", new BigDecimal(valeur))
                .param("le", Timestamp.from(Instant.now().minus(avant))).update();
    }

    private MockHttpServletRequestBuilder rapport(String type, String axe) {
        return rapport(type, axe, moisPrecedent);
    }

    private MockHttpServletRequestBuilder rapport(String type, String axe, LocalDate periodeA) {
        return get(RAPPORTS).param("rapport", type).param("periodicite", "MENSUELLE").param("periodeA", periodeA.toString())
                .param("axe", axe);
    }

    private void servir(LocalDate jour, UUID recette, String nom, int portions) {
        proprietaire().sql("""
                INSERT INTO production.production (locataire_id, id, site_id, jour, type_repas_id, recette_id, nom_mets, planifiee, produite,
                                                   servie, saisie_par, saisie_le)
                VALUES (:t, gen_random_uuid(), :site, :jour, :type, :recette, :nom, :portions, :portions, :portions, 'essai', now())
                """).param("t", jeu.locataire).param("site", jeu.site).param("jour", jour).param("type", UUID.fromString(diner))
                .param("recette", recette).param("nom", nom).param("portions", portions).update();
    }

    private void prestataire() {
        UUID prestataire = UUID.randomUUID();
        proprietaire().sql("INSERT INTO organisation.partenaire (locataire_id, id, nature, code, nom) VALUES (:t, :id, 'PRESTATAIRE', "
                + "'BOREAL', 'Services Boréal')").param("t", jeu.locataire).param("id", prestataire).update();
        proprietaire().sql("INSERT INTO organisation.affectation_site (locataire_id, id, partenaire_id, installation_id, debut) VALUES "
                + "(:t, gen_random_uuid(), :p, :s, DATE '2020-01-01')").param("t", jeu.locataire).param("p", prestataire)
                .param("s", jeu.site).update();
    }

    private void perdre() {
        perdre(UUID.randomUUID(), 4, "12.00");
    }

    private void perdre(UUID cause, int quantite, String valeur) {
        proprietaire().sql("""
                INSERT INTO production.perte (locataire_id, id, site_id, jour, type_repas_id, objet_nature, objet_id, objet_nom, quantite,
                                              categorie_id, cause_id, valeur, valeur_partielle, depassement_confirme, saisie_par, saisie_le)
                VALUES (:t, gen_random_uuid(), :site, :jour, NULL, 'METS', :objet, 'Pouding', :quantite, gen_random_uuid(), :cause,
                        :valeur, false, false, 'essai', now())
                """).param("t", jeu.locataire).param("site", jeu.site).param("jour", aujourdhui).param("objet", jeu.pouding)
                .param("quantite", quantite).param("cause", cause).param("valeur", new BigDecimal(valeur)).update();
    }

    private String valeurDesignee(String role, String code) throws Exception {
        String catalogue = idCree(envoyer(post(CATALOGUES), pilote, "{\"code\": \"" + role.replace('.', '-')
                + "\", \"libelles\": {\"fr-CA\": \"Catalogue\"}}"));
        String valeur = idCree(envoyer(post(CATALOGUES + "/" + catalogue + "/valeurs"), pilote, "{\"code\": \"" + code
                + "\", \"libelles\": {\"fr-CA\": \"" + code + "\"}, \"effetDu\": \"2026-01-01\"}"));
        envoyer(post("/api/v1/referentiels/designations"), pilote, "{\"role\": \"" + role + "\", \"catalogueId\": \"" + catalogue + "\"}")
                .andExpect(status().isNoContent());
        return valeur;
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
