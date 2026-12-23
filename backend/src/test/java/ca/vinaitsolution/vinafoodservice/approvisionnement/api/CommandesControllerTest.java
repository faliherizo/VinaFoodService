package ca.vinaitsolution.vinafoodservice.approvisionnement.api;

import ca.vinaitsolution.vinafoodservice.approvisionnement.doublure.ApprovisionnementJeuEssai;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Besoins calculés, préparation, ajustement, validation et bon de commande de bout en bout sur PostgreSQL réel (VF-09, EF-36, EF-37) :
 * menus d'un cycle approuvé, présences prévues des cédules, offres et prix du jeu du coût de revient.
 */
class CommandesControllerTest extends IntegrationPostgres {

    private static final String RACINE = "/api/v1/approvisionnement";
    private static final String COMMANDES = RACINE + "/commandes";
    private static final String SI_CORRESPOND = "If-Match";

    private ApprovisionnementJeuEssai jeu;
    private String chef;
    private String conseiller;
    private String configuratrice;
    private String lectrice;

    @BeforeEach
    void preparerLeTenant() {
        jeu = new ApprovisionnementJeuEssai(proprietaire()).preparer();
        chef = Jetons.porteur(jeu.locataire(), "approvisionnement.lire", "approvisionnement.ecrire");
        conseiller = Jetons.porteur(jeu.locataire(), "approvisionnement.lire", "approvisionnement.valider");
        configuratrice = Jetons.porteur(jeu.locataire(), "approvisionnement.lire", "approvisionnement.configurer");
        lectrice = Jetons.porteur(jeu.locataire(), "approvisionnement.lire");
    }

    @Test
    void doitCalculerLesBesoinsDesMenusApprouvesSelonLesPresencesPrevues() throws Exception {
        // Act
        ResultActions reponse = envoyer(get(RACINE + "/sites/" + jeu.cout.site + "/besoins").param("du", jour(0)).param("au", jour(2)),
                lectrice);

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$.repartition").value("parts-egales"))
                .andExpect(jsonPath("$.estStockTenu").value(true))
                .andExpect(jsonPath("$.estPrevisionDesignee").value(true))
                .andExpect(jsonPath("$.besoins", hasSize(3)))
                .andExpect(jsonPath("$.besoins[?(@.denreeId == '" + jeu.cout.poulet + "')].menus").value(9.0))
                .andExpect(jsonPath("$.besoins[?(@.denreeId == '" + jeu.cout.lait + "')].net").value(2.4))
                .andExpect(jsonPath("$.besoins[?(@.denreeId == '" + jeu.cout.farine + "')].menus").value(0.18))
                .andExpect(jsonPath("$.lacunes.joursSansMenu", hasSize(0)));
    }

    @Test
    void doitSignalerLesJoursSansMenuApprouve() throws Exception {
        // Act
        ResultActions reponse = envoyer(get(RACINE + "/sites/" + jeu.cout.site + "/besoins").param("du", jour(-1)).param("au", jour(0)),
                lectrice);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.lacunes.joursSansMenu[0]").value(jour(-1)));
    }

    @Test
    void doitRefuserUnePeriodeDeBesoinsTropLongue() throws Exception {
        // Act
        ResultActions reponse = envoyer(get(RACINE + "/sites/" + jeu.cout.site + "/besoins").param("du", jour(0)).param("au", jour(31)),
                lectrice);

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].code").value("approvisionnement.besoins.periode-invalide"));
    }

    @Test
    void doitRendreIntrouvableLesBesoinsDUnSiteInconnu() throws Exception {
        // Act
        ResultActions reponse = envoyer(get(RACINE + "/sites/" + UUID.randomUUID() + "/besoins").param("du", jour(0)).param("au", jour(0)),
                lectrice);

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void doitListerLesFournisseursSousContratDuSite() throws Exception {
        // Act
        ResultActions reponse = envoyer(get(RACINE + "/sites/" + jeu.cout.site + "/fournisseurs"), lectrice);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$[*].nom").value(contains("Aliments Sud",
                "Distribution Nord")));
    }

    @Test
    void doitPreparerUneCommandeArrondieALUniteDeCommande() throws Exception {
        // Act
        ResultActions reponse = preparer(jeu.cout.nord);

        // Assert
        reponse.andExpect(status().isCreated()).andExpect(header().string(HttpHeaders.ETAG, "\"0\""))
                .andExpect(header().string(HttpHeaders.LOCATION, matchesPattern(COMMANDES + "/.+")))
                .andExpect(jsonPath("$.numero").value(matchesPattern("C-\\d{4}-0001")));
        String commande = JsonPath.read(contenu(reponse), "$.id");
        envoyer(get(COMMANDES + "/" + commande), chef).andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ETAG, "\"0\""))
                .andExpect(jsonPath("$.commande.etat").value("BROUILLON"))
                .andExpect(jsonPath("$.commande.fournisseur").value("Distribution Nord"))
                .andExpect(jsonPath("$.lignes", hasSize(2)))
                .andExpect(jsonPath("$.lignes[?(@.denreeId == '" + jeu.cout.poulet + "')].quantite").value(1.0))
                .andExpect(jsonPath("$.lignes[?(@.denreeId == '" + jeu.cout.poulet + "')].prix").value(89.5));
    }

    @Test
    void doitNumeroterLesCommandesSuccessivesDuTenant() throws Exception {
        // Arrange
        preparer(jeu.cout.nord).andExpect(status().isCreated());

        // Act
        ResultActions reponse = preparer(jeu.cout.sud);

        // Assert
        reponse.andExpect(status().isCreated()).andExpect(jsonPath("$.numero").value(matchesPattern("C-\\d{4}-0002")));
    }

    @Test
    void doitRefuserUnFournisseurSansContratAuSite() throws Exception {
        // Act
        ResultActions reponse = preparer(jeu.cout.horsSite);

        // Assert
        reponse.andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("approvisionnement.commande.fournisseur-sans-contrat"));
    }

    @Test
    void doitRefuserUnePreparationIncomplete() throws Exception {
        // Act
        ResultActions reponse = envoyer(post(COMMANDES), chef, "{\"siteId\": \"" + jeu.cout.site + "\", \"du\": \"" + jour(0)
                + "\", \"au\": \"" + jour(1) + "\"}");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[*].champ").value(
                containsInAnyOrder("fournisseurId", "livraisonLe")));
    }

    @Test
    void doitRefuserUnePreparationSansSite() throws Exception {
        // Act
        ResultActions reponse = envoyer(post(COMMANDES), chef, "{\"fournisseurId\": \"" + jeu.cout.nord + "\"}");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("siteId"));
    }

    @Test
    void doitRefuserLaPreparationSansPermissionDEcrire() throws Exception {
        // Act
        ResultActions reponse = envoyer(post(COMMANDES), conseiller, demande(jeu.cout.nord));

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitAjusterUneQuantiteSurLaVersionLue() throws Exception {
        // Arrange
        String commande = commande(jeu.cout.nord);

        // Act
        ResultActions reponse = ajuster(commande, "\"0\"", "3");

        // Assert
        reponse.andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"1\""));
        envoyer(get(COMMANDES + "/" + commande), chef)
                .andExpect(jsonPath("$.lignes[?(@.denreeId == '" + jeu.cout.poulet + "')].quantite").value(3.0))
                .andExpect(jsonPath("$.lignes[?(@.denreeId == '" + jeu.cout.poulet + "')].proposee").value(1.0));
    }

    @Test
    void doitRefuserUnAjustementSurUneVersionPerimee() throws Exception {
        // Arrange
        String commande = commande(jeu.cout.nord);
        ajuster(commande, "\"0\"", "3").andExpect(status().isNoContent());

        // Act
        ResultActions reponse = ajuster(commande, "\"0\"", "4");

        // Assert
        reponse.andExpect(status().isConflict());
    }

    @Test
    void doitExigerLaVersionLuePourAjuster() throws Exception {
        // Arrange
        String commande = commande(jeu.cout.nord);

        // Act
        ResultActions reponse = envoyer(put(COMMANDES + "/" + commande + "/lignes/" + jeu.cout.poulet), chef, "{\"quantite\": 2}");

        // Assert
        reponse.andExpect(status().isPreconditionRequired());
    }

    @Test
    void doitRefuserUneQuantiteInvalide() throws Exception {
        // Arrange
        String commande = commande(jeu.cout.nord);

        // Act
        ResultActions reponse = ajuster(commande, "\"0\"", "-1");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].code").value("approvisionnement.commande.quantite-invalide"));
    }

    @Test
    void doitValiderPuisEnvoyerLeBonAuCourrielDuFournisseur() throws Exception {
        // Arrange
        reglerCanal("\"0\"", "commandes@nord.example").andExpect(status().isNoContent());
        String commande = commande(jeu.cout.nord);
        transition(commande, "soumission", "\"0\"", chef).andExpect(status().isNoContent());

        // Act
        ResultActions reponse = transition(commande, "validation", "\"1\"", conseiller);

        // Assert
        reponse.andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"2\""));
        envoyer(get(COMMANDES + "/" + commande), lectrice).andExpect(jsonPath("$.commande.etat").value("ENVOYEE"))
                .andExpect(jsonPath("$.envoyeeLe").isNotEmpty());
        assertThat(proprietaire().sql("SELECT destinataire FROM notification.notification WHERE locataire_id = :t AND type = 'BON_DE_COMMANDE'")
                .param("t", jeu.locataire()).query(String.class).list()).containsExactly("commandes@nord.example");
    }

    @Test
    void doitRendreLeBonDeCommandeEnvoyeEnPdf() throws Exception {
        // Arrange
        String commande = envoyee();

        // Act
        ResultActions reponse = envoyer(get(COMMANDES + "/" + commande + "/bon").param("langue", "en-CA"), lectrice);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, matchesPattern("attachment; filename=.*C-\\d{4}-0001\\.pdf.*")));
        assertThat(new String(reponse.andReturn().getResponse().getContentAsByteArray(), 0, 5, StandardCharsets.US_ASCII))
                .isEqualTo("%PDF-");
    }

    @Test
    void doitRefuserLeBonDUneCommandeNonEnvoyee() throws Exception {
        // Arrange
        String commande = commande(jeu.cout.nord);

        // Act
        ResultActions reponse = envoyer(get(COMMANDES + "/" + commande + "/bon"), lectrice);

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("approvisionnement.commande.bon-indisponible"));
    }

    @Test
    void doitRendreIntrouvableLeBonDUneCommandeInconnue() throws Exception {
        // Act
        ResultActions reponse = envoyer(get(COMMANDES + "/" + UUID.randomUUID() + "/bon"), lectrice);

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void doitRendreLeBonEnFrancaisPlutotQueRefuserUneLangueNonOfferte() throws Exception {
        // Arrange
        String commande = envoyee();

        // Act
        ResultActions reponse = envoyer(get(COMMANDES + "/" + commande + "/bon").param("langue", "es-MX"), lectrice);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(content().contentType(MediaType.APPLICATION_PDF));
        assertThat(texte(reponse.andReturn().getResponse().getContentAsByteArray())).contains("Bon de commande")
                .doesNotContain("Purchase order");
    }

    private static String texte(byte[] octets) throws IOException {
        try (PDDocument pdf = Loader.loadPDF(octets)) {
            return new PDFTextStripper().getText(pdf);
        }
    }

    @Test
    void doitRendreIntrouvableAuFournisseurLeBonEnvoyeAUnConcurrent() throws Exception {
        // Arrange
        String commande = envoyee();
        String concurrent = rattache(jeu.cout.sud);

        // Act
        ResultActions reponse = envoyer(get(COMMANDES + "/" + commande), concurrent);

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void doitRendreIntrouvablesLesBesoinsDUnSiteHorsPortee() throws Exception {
        // Arrange
        String limitee = Jetons.porteurLimite(jeu.locataire(), UUID.randomUUID(), "approvisionnement.lire");

        // Act
        ResultActions reponse = envoyer(get(RACINE + "/sites/" + jeu.cout.site + "/besoins").param("du", jour(0)).param("au", jour(0)),
                limitee);

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void doitRefuserLaValidationParLAuteurDeLaSoumission() throws Exception {
        // Arrange
        String polyvalente = Jetons.porteur(jeu.locataire(), "approvisionnement.lire", "approvisionnement.ecrire", "approvisionnement.valider");
        String commande = JsonPath.read(contenu(envoyer(post(COMMANDES), polyvalente, demande(jeu.cout.nord))), "$.id");
        transition(commande, "soumission", "\"0\"", polyvalente).andExpect(status().isNoContent());

        // Act
        ResultActions reponse = transition(commande, "validation", "\"1\"", polyvalente);

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("approvisionnement.commande.validation-par-l-auteur"));
    }

    @Test
    void doitRetournerLaCommandeAuChefAvecUnCommentaire() throws Exception {
        // Arrange
        String commande = commande(jeu.cout.nord);
        transition(commande, "soumission", "\"0\"", chef).andExpect(status().isNoContent());

        // Act
        ResultActions reponse = envoyer(post(COMMANDES + "/" + commande + "/retour").header(SI_CORRESPOND, "\"1\""), conseiller,
                "{\"commentaire\": \"Réduisez le poulet : livraison partielle la semaine dernière.\"}");

        // Assert
        reponse.andExpect(status().isNoContent());
        envoyer(get(COMMANDES + "/" + commande), chef).andExpect(jsonPath("$.commande.etat").value("BROUILLON"))
                .andExpect(jsonPath("$.commentaire").value("Réduisez le poulet : livraison partielle la semaine dernière."));
    }

    @Test
    void doitRefuserUnAjustementDUneCommandeSoumise() throws Exception {
        // Arrange
        String commande = commande(jeu.cout.nord);
        transition(commande, "soumission", "\"0\"", chef).andExpect(status().isNoContent());

        // Act
        ResultActions reponse = ajuster(commande, "\"1\"", "2");

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("approvisionnement.commande.non-modifiable"));
    }

    @Test
    void doitListerEtFiltrerLesCommandes() throws Exception {
        // Arrange
        commande(jeu.cout.nord);
        commande(jeu.cout.sud);

        // Act
        ResultActions reponse = envoyer(get(COMMANDES).param("fournisseurId", jeu.cout.sud.toString()).param("etat", "BROUILLON"), lectrice);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elements[0].fournisseur").value("Aliments Sud"))
                .andExpect(jsonPath("$.elements[0].lignes").value(1));
    }

    @Test
    void doitLimiterLeFournisseurAuxBonsEnvoyesQuiLuiSontAdresses() throws Exception {
        // Arrange
        String brouillon = commande(jeu.cout.nord);
        String envoyee = envoyee();
        String duFournisseur = rattache(jeu.cout.nord);

        // Act
        ResultActions reponse = envoyer(get(COMMANDES), duFournisseur);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1)).andExpect(jsonPath("$.elements[0].id").value(envoyee));
        envoyer(get(COMMANDES + "/" + brouillon), duFournisseur).andExpect(status().isNotFound());
    }

    @Test
    void doitRetrancherLesQuantitesEnvoyeesEnAttenteDeLivraison() throws Exception {
        // Arrange
        envoyee();

        // Act
        ResultActions reponse = envoyer(get(RACINE + "/sites/" + jeu.cout.site + "/besoins").param("du", jour(0)).param("au", jour(2)),
                lectrice);

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$.besoins[?(@.denreeId == '" + jeu.cout.poulet + "')].enAttente").value(18.0))
                .andExpect(jsonPath("$.besoins[?(@.denreeId == '" + jeu.cout.poulet + "')].net").value(0.0));
    }

    @Test
    void doitRefuserUnePreparationSansBesoinNetOffertParLeFournisseur() throws Exception {
        // Arrange
        envoyee();

        // Act
        ResultActions reponse = preparer(jeu.cout.sud);

        // Assert
        reponse.andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("approvisionnement.commande.aucune-ligne"));
    }

    @Test
    void doitRendreIntrouvableAuFournisseurUnBonNonEnvoye() throws Exception {
        // Arrange
        String commande = commande(jeu.cout.nord);
        String duFournisseur = rattache(jeu.cout.nord);

        // Act
        ResultActions reponse = envoyer(get(COMMANDES + "/" + commande), duFournisseur);

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void doitRendreIntrouvableLaCommandeDUnAutreTenant() throws Exception {
        // Arrange
        String commande = commande(jeu.cout.nord);
        String etranger = Jetons.porteur(UUID.randomUUID(), "approvisionnement.lire");

        // Act
        ResultActions reponse = envoyer(get(COMMANDES + "/" + commande), etranger);

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void doitRendreIntrouvableLaCommandeDUnSiteHorsPortee() throws Exception {
        // Arrange
        String commande = commande(jeu.cout.nord);
        String ailleurs = Jetons.porteurLimite(jeu.locataire(), jeu.cout.autreSite, "approvisionnement.lire");

        // Act
        ResultActions reponse = envoyer(get(COMMANDES + "/" + commande), ailleurs);

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void doitLireLeCanalJamaisRegleEnVersionZero() throws Exception {
        // Act
        ResultActions reponse = envoyer(get(RACINE + "/fournisseurs/" + jeu.cout.nord + "/canal"), lectrice);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(header().string(HttpHeaders.ETAG, "\"0\""))
                .andExpect(jsonPath("$.courriel").doesNotExist());
    }

    @Test
    void doitRendreIntrouvableAuFournisseurLeCanalDUnConcurrent() throws Exception {
        // Arrange
        String duFournisseur = rattache(jeu.cout.nord);

        // Act
        ResultActions reponse = envoyer(get(RACINE + "/fournisseurs/" + jeu.cout.sud + "/canal"), duFournisseur);

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void doitLaisserAuFournisseurLeCanalDuSien() throws Exception {
        // Arrange
        String duFournisseur = rattache(jeu.cout.nord);

        // Act
        ResultActions reponse = envoyer(get(RACINE + "/fournisseurs/" + jeu.cout.nord + "/canal"), duFournisseur);

        // Assert
        reponse.andExpect(status().isOk());
    }

    @Test
    void doitReglerLeCanalPuisLeRelire() throws Exception {
        // Act
        ResultActions reponse = reglerCanal("\"0\"", "commandes@nord.example");

        // Assert
        reponse.andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"1\""));
        envoyer(get(RACINE + "/fournisseurs/" + jeu.cout.nord + "/canal"), lectrice).andExpect(jsonPath("$.courriel")
                .value("commandes@nord.example"));
    }

    @Test
    void doitRefuserUnCanalReglePlusieursFoisSurLaMemeVersion() throws Exception {
        // Arrange
        reglerCanal("\"0\"", "commandes@nord.example").andExpect(status().isNoContent());

        // Act
        ResultActions reponse = reglerCanal("\"0\"", "autre@nord.example");

        // Assert
        reponse.andExpect(status().isConflict());
    }

    @Test
    void doitRefuserUnCourrielInvalide() throws Exception {
        // Act
        ResultActions reponse = reglerCanal("\"0\"", "pas une adresse");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].code").value("approvisionnement.canal.courriel-invalide"));
    }

    @Test
    void doitRefuserLeReglageDuCanalAUnePorteeLimitee() throws Exception {
        // Arrange
        String limitee = Jetons.porteurLimite(jeu.locataire(), jeu.cout.site, "approvisionnement.lire", "approvisionnement.configurer");

        // Act
        ResultActions reponse = envoyer(put(RACINE + "/fournisseurs/" + jeu.cout.nord + "/canal").header(SI_CORRESPOND, "\"0\""), limitee,
                "{\"courriel\": \"commandes@nord.example\"}");

        // Assert
        reponse.andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("approvisionnement.canal.hors-portee"));
    }

    @Test
    void doitRendreIntrouvableLeCanalDUnFournisseurInconnu() throws Exception {
        // Act
        ResultActions reponse = envoyer(get(RACINE + "/fournisseurs/" + UUID.randomUUID() + "/canal"), lectrice);

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void doitRendreIntrouvablesLesFournisseursDUnSiteInconnu() throws Exception {
        // Arrange
        String site = RACINE + "/sites/" + UUID.randomUUID() + "/fournisseurs";

        // Act
        ResultActions reponse = envoyer(get(site), lectrice);

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void doitRendreIntrouvablesLesFournisseursDUnSiteHorsPortee() throws Exception {
        // Arrange
        String limitee = Jetons.porteurLimite(jeu.locataire(), UUID.randomUUID(), "approvisionnement.lire");

        // Act
        ResultActions reponse = envoyer(get(RACINE + "/sites/" + jeu.cout.site + "/fournisseurs"), limitee);

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void doitRendreIntrouvableLaPreparationPourUnSiteInconnu() throws Exception {
        // Arrange
        String inconnu = demande(jeu.cout.nord).replace(jeu.cout.site.toString(), UUID.randomUUID().toString());

        // Act
        ResultActions reponse = envoyer(post(COMMANDES), chef, inconnu);

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void doitRendreIntrouvableLaPreparationPourUnSiteHorsPortee() throws Exception {
        // Arrange
        String limitee = Jetons.porteurLimite(jeu.locataire(), UUID.randomUUID(), "approvisionnement.lire", "approvisionnement.ecrire");

        // Act
        ResultActions reponse = envoyer(post(COMMANDES), limitee, demande(jeu.cout.nord));

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void doitRefuserUneLivraisonPasseeEtUnePeriodeInversee() throws Exception {
        // Arrange
        String corps = "{\"siteId\": \"" + jeu.cout.site + "\", \"fournisseurId\": \"" + jeu.cout.nord + "\", \"du\": \"" + jour(2)
                + "\", \"au\": \"" + jour(0) + "\", \"livraisonLe\": \"" + jour(-3) + "\"}";

        // Act
        ResultActions reponse = envoyer(post(COMMANDES), chef, corps);

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[?(@.champ == 'livraisonLe')].code").value("approvisionnement.commande.livraison-invalide"))
                .andExpect(jsonPath("$.erreurs[*].code").value(hasItem("approvisionnement.besoins.periode-invalide")));
    }

    @Test
    void doitRefuserUnePreparationSurDesJoursSansMenu() throws Exception {
        // Arrange
        String corps = "{\"siteId\": \"" + jeu.cout.site + "\", \"fournisseurId\": \"" + jeu.cout.nord + "\", \"du\": \"" + jour(-1)
                + "\", \"au\": \"" + jour(-1) + "\", \"livraisonLe\": \"" + jour(-1) + "\"}";

        // Act
        ResultActions reponse = envoyer(post(COMMANDES), chef, corps);

        // Assert
        reponse.andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("approvisionnement.commande.aucune-ligne"));
    }

    @Test
    void doitReglerLeCanalAuPortailSeulementParUnCourrielVide() throws Exception {
        // Arrange
        reglerCanal("\"0\"", "commandes@nord.example").andExpect(status().isNoContent());

        // Act
        ResultActions reponse = reglerCanal("\"1\"", " ");

        // Assert
        reponse.andExpect(status().isNoContent());
        envoyer(get(RACINE + "/fournisseurs/" + jeu.cout.nord + "/canal"), lectrice)
                .andExpect(jsonPath("$.courriel").doesNotExist()).andExpect(jsonPath("$.version").value(2));
    }

    @Test
    void doitRendreIntrouvableLeReglageDuCanalDUnFournisseurInconnu() throws Exception {
        // Act
        ResultActions reponse = envoyer(put(RACINE + "/fournisseurs/" + UUID.randomUUID() + "/canal").header(SI_CORRESPOND, "\"0\""),
                configuratrice, "{\"courriel\": \"commandes@nord.example\"}");

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    private String envoyee() throws Exception {
        return expedier(commande(jeu.cout.nord));
    }

    private String expedier(String commande) throws Exception {
        transition(commande, "soumission", "\"0\"", chef).andExpect(status().isNoContent());
        transition(commande, "validation", "\"1\"", conseiller).andExpect(status().isNoContent());
        return commande;
    }

    private String commande(UUID fournisseur) throws Exception {
        return JsonPath.read(contenu(preparer(fournisseur).andExpect(status().isCreated())), "$.id");
    }

    private ResultActions preparer(UUID fournisseur) throws Exception {
        return envoyer(post(COMMANDES), chef, demande(fournisseur));
    }

    private String demande(UUID fournisseur) {
        return "{\"siteId\": \"" + jeu.cout.site + "\", \"fournisseurId\": \"" + fournisseur + "\", \"du\": \"" + jour(0)
                + "\", \"au\": \"" + jour(2) + "\", \"livraisonLe\": \"" + jour(0) + "\"}";
    }

    private ResultActions ajuster(String commande, String version, String quantite) throws Exception {
        return envoyer(put(COMMANDES + "/" + commande + "/lignes/" + jeu.cout.poulet).header(SI_CORRESPOND, version), chef,
                "{\"quantite\": " + quantite + "}");
    }

    private ResultActions transition(String commande, String action, String version, String jeton) throws Exception {
        return envoyer(post(COMMANDES + "/" + commande + "/" + action).header(SI_CORRESPOND, version), jeton);
    }

    private ResultActions reglerCanal(String version, String courriel) throws Exception {
        return envoyer(put(RACINE + "/fournisseurs/" + jeu.cout.nord + "/canal").header(SI_CORRESPOND, version), configuratrice,
                "{\"courriel\": \"" + courriel + "\"}");
    }

    private String rattache(UUID fournisseur) {
        String jeton = Jetons.porteur(jeu.locataire(), "approvisionnement.lire", "tarification.lire");
        proprietaire().sql("INSERT INTO identite.appartenance_organisation (locataire_id, utilisateur_id, partenaire_id) "
                        + "SELECT locataire_id, id, :p FROM identite.utilisateur WHERE locataire_id = :l AND sujet = :s")
                .param("l", jeu.locataire()).param("p", fournisseur).param("s", Jetons.sujet("approvisionnement.lire", "tarification.lire"))
                .update();
        return jeton;
    }

    private String jour(int decalage) {
        LocalDate jour = jeu.debut.plusDays(decalage);
        return jour.toString();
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
}
