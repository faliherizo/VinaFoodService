package ca.vinaitsolution.vinafoodservice.approvisionnement.api;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.SortEnvoisCommandes;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.SortEnvoiVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.doublure.ApprovisionnementJeuEssai;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.evenement.EnvoiBonAbandonne;
import ca.vinaitsolution.vinafoodservice.integration.domaine.evenement.EnvoiBonAccuse;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Cycle de vie des commandes de bout en bout sur PostgreSQL réel (VF-92, EF-36, EF-37 ; ADR 0206) : confirmation, annulation motivée
 * qui libère l'engagement, avenant tracé, échec d'envoi par canal et renvoi, statut dérivé dans la liste et le détail.
 */
class CycleCommandeControllerTest extends IntegrationPostgres {

    private static final String COMMANDES = "/api/v1/approvisionnement/commandes";
    private static final String SI_CORRESPOND = "If-Match";

    @Autowired
    private SortEnvoisCommandes sorts;

    @Autowired
    private ApplicationEventPublisher evenements;

    private ApprovisionnementJeuEssai jeu;
    private String chef;
    private String conseiller;
    private String lectrice;

    @BeforeEach
    void preparerLeTenant() {
        jeu = new ApprovisionnementJeuEssai(proprietaire()).preparer();
        chef = Jetons.porteur(jeu.locataire(), "approvisionnement.lire", "approvisionnement.ecrire");
        conseiller = Jetons.porteur(jeu.locataire(), "approvisionnement.lire", "approvisionnement.valider");
        lectrice = Jetons.porteur(jeu.locataire(), "approvisionnement.lire");
    }

    @Test
    void doitConfirmerUneCommandeEnvoyee() throws Exception {
        // Arrange
        String commande = envoyee();

        // Act
        ResultActions reponse = action(commande + "/confirmation", "\"2\"", conseiller);

        // Assert
        reponse.andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"3\""));
        envoyer(get(COMMANDES + "/" + commande), lectrice).andExpect(jsonPath("$.commande.etat").value("CONFIRMEE"))
                .andExpect(jsonPath("$.commande.statut").value("CONFIRMEE"))
                .andExpect(jsonPath("$.confirmation.origine").value("INTERNE"))
                .andExpect(jsonPath("$.confirmation.par").isNotEmpty());
        envoyer(get(COMMANDES).param("statut", "CONFIRMEE"), lectrice).andExpect(jsonPath("$.elements[*].id").value(contains(commande)));
    }

    @Test
    void doitRefuserDeConfirmerUnBrouillon() throws Exception {
        // Arrange
        String commande = commande();

        // Act
        ResultActions reponse = action(commande + "/confirmation", "\"0\"", conseiller);

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("approvisionnement.commande.transition-invalide"));
    }

    @Test
    void doitExigerLaVersionLuePourConfirmer() throws Exception {
        // Arrange
        String commande = envoyee();

        // Act
        ResultActions reponse = envoyer(post(COMMANDES + "/" + commande + "/confirmation"), conseiller);

        // Assert
        reponse.andExpect(status().isPreconditionRequired());
    }

    @ParameterizedTest
    @ValueSource(strings = {"confirmation", "annulation", "avenants", "renvoi"})
    void doitRefuserUneActionSurUneVersionDepassee(String nom) throws Exception {
        // Arrange
        String commande = envoyee();

        // Act
        ResultActions reponse = action(commande + "/" + nom, "\"1\"", conseiller, corps(nom));

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("commun.conflit.modification-concurrente"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"confirmation", "annulation", "avenants", "renvoi"})
    void doitRendreIntrouvableLaCommandeDUnAutreTenant(String nom) throws Exception {
        // Arrange
        String commande = envoyee();
        String etranger = Jetons.porteur(UUID.randomUUID(), "approvisionnement.lire", "approvisionnement.valider");

        // Act
        ResultActions reponse = action(commande + "/" + nom, "\"2\"", etranger, corps(nom));

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void doitRefuserLaConfirmationSansPermissionDeValider() throws Exception {
        // Arrange
        String commande = envoyee();

        // Act
        ResultActions reponse = action(commande + "/confirmation", "\"2\"", chef);

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitRendreIntrouvableLaCommandeDUnSiteHorsPortee() throws Exception {
        // Arrange
        String commande = envoyee();
        String limite = Jetons.porteurLimite(jeu.locataire(), UUID.randomUUID(), "approvisionnement.lire", "approvisionnement.valider");

        // Act
        ResultActions reponse = action(commande + "/annulation", "\"2\"", limite, "{\"motif\": \"Hors portée\"}");

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void doitAnnulerUneCommandeEnvoyeeEtLibererSonEngagement() throws Exception {
        // Arrange
        String commande = envoyee();
        BigDecimal engageAvant = engage(commande);

        // Act
        ResultActions reponse = action(commande + "/annulation", "\"2\"", conseiller, "{\"motif\": \"Site fermé par le feu\"}");

        // Assert
        reponse.andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"3\""));
        envoyer(get(COMMANDES + "/" + commande), lectrice).andExpect(jsonPath("$.commande.statut").value("ANNULEE"))
                .andExpect(jsonPath("$.annulation.motif").value("Site fermé par le feu"));
        assertThat(engageAvant).isPositive();
        assertThat(engage(commande)).isEqualByComparingTo(BigDecimal.ZERO);
        envoyer(get(COMMANDES + "/" + commande + "/bon"), lectrice).andExpect(status().isConflict());
    }

    @Test
    void doitLaisserLeFournisseurRattacheLireLaCommandeAnnuleeApresLEnvoi() throws Exception {
        // Arrange
        String commande = envoyee();
        action(commande + "/annulation", "\"2\"", conseiller, "{\"motif\": \"Doublon\"}").andExpect(status().isNoContent());
        String rattache = Jetons.porteurRattache(jeu.locataire(), jeu.cout.nord, "approvisionnement.lire", "tarification.lire");

        // Act
        ResultActions reponse = envoyer(get(COMMANDES + "/" + commande), rattache);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.annulation.motif").value("Doublon"));
    }

    @Test
    void doitAnnulerUnBrouillonSansToucherAuJournal() throws Exception {
        // Arrange
        String commande = commande();

        // Act
        ResultActions reponse = action(commande + "/annulation", "\"0\"", conseiller, "{\"motif\": \"Doublon\"}");

        // Assert
        reponse.andExpect(status().isNoContent());
        assertThat(engage(commande)).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void doitRefuserUneAnnulationSansMotif() throws Exception {
        // Arrange
        String commande = envoyee();

        // Act
        ResultActions reponse = action(commande + "/annulation", "\"2\"", conseiller, "{\"motif\": \"  \"}");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("motif"))
                .andExpect(jsonPath("$.erreurs[0].code").value("approvisionnement.commande.motif-annulation-invalide"));
    }

    @Test
    void doitRefuserDAnnulerUneCommandeDontLaReceptionEstCommencee() throws Exception {
        // Arrange
        String commande = envoyee();
        String receveur = Jetons.porteur(jeu.locataire(), "approvisionnement.lire", "approvisionnement.recevoir");
        envoyer(post(COMMANDES + "/" + commande + "/reception"), receveur,
                "{\"numeroBonLivraison\": \"BL-1\", \"livreeLe\": \"" + LocalDate.now(Jetons.FUSEAU_TENANT) + "\"}")
                .andExpect(status().isCreated());

        // Act
        ResultActions reponse = action(commande + "/annulation", "\"2\"", conseiller, "{\"motif\": \"Trop tard\"}");

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("approvisionnement.commande.reception-commencee"));
    }

    @Test
    void doitEtablirUnAvenantTraceEtLeRenvoyer() throws Exception {
        // Arrange
        String commande = envoyee();

        // Act
        ResultActions reponse = action(commande + "/avenants", "\"2\"", conseiller, avenant("Hausse des présences", jeu.cout.poulet, "4"));

        // Assert
        reponse.andExpect(status().isCreated()).andExpect(header().string(HttpHeaders.ETAG, "\"3\""))
                .andExpect(jsonPath("$.numero").value(1));
        envoyer(get(COMMANDES + "/" + commande), lectrice).andExpect(jsonPath("$.avenant").value(1))
                .andExpect(jsonPath("$.commande.statut").value("ENVOYEE"))
                .andExpect(jsonPath("$.lignes[?(@.denreeId == '" + jeu.cout.poulet + "')].quantite").value(4.0))
                .andExpect(jsonPath("$.avenants", hasSize(1)))
                .andExpect(jsonPath("$.avenants[0].motif").value("Hausse des présences"))
                .andExpect(jsonPath("$.avenants[0].lignes[0].avant").value(1.0))
                .andExpect(jsonPath("$.avenants[0].lignes[0].apres").value(4.0));
        assertThat(pdf(commande)).contains("Avenant 1").contains("Hausse des présences");
    }

    @Test
    void doitListerLesAvenantsDuPlusRecentAuPlusAncien() throws Exception {
        // Arrange
        String commande = envoyee();
        action(commande + "/avenants", "\"2\"", conseiller, avenant("Premier", jeu.cout.poulet, "4")).andExpect(status().isCreated());

        // Act
        ResultActions reponse = action(commande + "/avenants", "\"3\"", conseiller, avenant("Second", jeu.cout.poulet, "2"));

        // Assert
        reponse.andExpect(status().isCreated()).andExpect(jsonPath("$.numero").value(2));
        envoyer(get(COMMANDES + "/" + commande), lectrice).andExpect(jsonPath("$.avenants[*].numero").value(contains(2, 1)));
    }

    @Test
    void doitRefuserUnAvenantQuiNeChangeRien() throws Exception {
        // Arrange
        String commande = envoyee();

        // Act
        ResultActions reponse = action(commande + "/avenants", "\"2\"", conseiller, avenant("Rien", jeu.cout.poulet, "1"));

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].code").value("approvisionnement.avenant.sans-changement"));
    }

    @Test
    void doitRefuserUnAvenantAuxLignesEnDouble() throws Exception {
        // Arrange
        String commande = envoyee();
        String corps = "{\"motif\": \"Double\", \"lignes\": [{\"denreeId\": \"" + jeu.cout.poulet + "\", \"quantite\": 2}, "
                + "{\"denreeId\": \"" + jeu.cout.poulet + "\", \"quantite\": 3}]}";

        // Act
        ResultActions reponse = action(commande + "/avenants", "\"2\"", conseiller, corps);

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("lignes"))
                .andExpect(jsonPath("$.erreurs[0].code").value("approvisionnement.avenant.ligne-inconnue"));
    }

    @Test
    void doitRefuserUnAvenantSansLigneNiMotif() throws Exception {
        // Arrange
        String commande = envoyee();

        // Act
        ResultActions reponse = action(commande + "/avenants", "\"2\"", conseiller, "{\"lignes\": [null]}");

        // Assert
        reponse.andExpect(status().isBadRequest());
    }

    @Test
    void doitRefuserUnAvenantSurUnBrouillon() throws Exception {
        // Arrange
        String commande = commande();

        // Act
        ResultActions reponse = action(commande + "/avenants", "\"0\"", conseiller, avenant("Trop tôt", jeu.cout.poulet, "4"));

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("approvisionnement.commande.transition-invalide"));
    }

    @Test
    void doitConsignerLEchecDuCourrielPuisRenvoyerLeBon() throws Exception {
        // Arrange
        String commande = envoyee();
        sorts.echec(new LocataireId(jeu.locataire()), new SortEnvoiVue(UUID.fromString(commande), SortEnvoiVue.COURRIEL, 0,
                Instant.parse("2026-12-06T09:00:00Z")));
        envoyer(get(COMMANDES).param("statut", "ENVOI_EN_ECHEC"), lectrice).andExpect(jsonPath("$.elements[*].id").value(contains(commande)));
        envoyer(get(COMMANDES + "/" + commande), lectrice).andExpect(jsonPath("$.echecsEnvoi[0].canal").value("COURRIEL"));

        // Act
        ResultActions reponse = action(commande + "/renvoi", "\"3\"", conseiller);

        // Assert
        reponse.andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"4\""));
        envoyer(get(COMMANDES + "/" + commande), lectrice).andExpect(jsonPath("$.commande.statut").value("ENVOYEE"))
                .andExpect(jsonPath("$.echecsEnvoi", hasSize(0)));
    }

    @Test
    void doitConsignerLAbandonDeLEnvoiParApiPuisSonAccuse() throws Exception {
        // Arrange
        String commande = envoyee();
        LocataireId locataire = new LocataireId(jeu.locataire());
        evenements.publishEvent(new EnvoiBonAbandonne(locataire, UUID.fromString(commande), 0));
        envoyer(get(COMMANDES + "/" + commande), lectrice).andExpect(jsonPath("$.echecsEnvoi[0].canal").value("API"));

        // Act
        evenements.publishEvent(new EnvoiBonAccuse(locataire, UUID.fromString(commande), 0));

        // Assert
        envoyer(get(COMMANDES + "/" + commande), lectrice).andExpect(jsonPath("$.commande.statut").value("ENVOYEE"))
                .andExpect(jsonPath("$.version").value(4));
    }

    @Test
    void doitRenvoyerParLApiLeBonAbandonne() throws Exception {
        // Arrange
        String commande = envoyee();
        evenements.publishEvent(new EnvoiBonAbandonne(new LocataireId(jeu.locataire()), UUID.fromString(commande), 0));

        // Act
        ResultActions reponse = action(commande + "/renvoi", "\"3\"", conseiller);

        // Assert
        reponse.andExpect(status().isNoContent());
        envoyer(get(COMMANDES + "/" + commande), lectrice).andExpect(jsonPath("$.echecsEnvoi", hasSize(0)));
    }

    @Test
    void doitRefuserDeRenvoyerUnBonSansEchec() throws Exception {
        // Arrange
        String commande = envoyee();

        // Act
        ResultActions reponse = action(commande + "/renvoi", "\"2\"", conseiller);

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("approvisionnement.commande.envoi-non-en-echec"));
    }

    @Test
    void doitIgnorerLEchecDUneCommandeInconnue() throws Exception {
        // Arrange
        SortEnvoiVue inconnue = new SortEnvoiVue(UUID.randomUUID(), SortEnvoiVue.API, 0, Instant.parse("2026-12-06T09:00:00Z"));

        // Act
        sorts.echec(new LocataireId(jeu.locataire()), inconnue);

        // Assert
        envoyer(get(COMMANDES).param("statut", "ENVOI_EN_ECHEC"), lectrice).andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void doitRetirerLEnvoiParApiEnAttenteDuBonRemplaceParLAvenant() throws Exception {
        // Arrange
        String commande = envoyee();
        envoiEnAttente(commande, 0);

        // Act
        action(commande + "/avenants", "\"2\"", conseiller, avenant("Hausse des présences", jeu.cout.poulet, "4"))
                .andExpect(status().isCreated());

        // Assert
        assertThat(etatEnvoi(commande, 0)).isEqualTo("RETIRE");
    }

    @Test
    void doitRetirerLEnvoiParApiEnAttenteDUneCommandeAnnulee() throws Exception {
        // Arrange
        String commande = envoyee();
        envoiEnAttente(commande, 0);

        // Act
        action(commande + "/annulation", "\"2\"", conseiller, "{\"motif\": \"Site fermé\"}").andExpect(status().isNoContent());

        // Assert
        assertThat(etatEnvoi(commande, 0)).isEqualTo("RETIRE");
    }

    @Test
    void doitIgnorerLAbandonDUnBonRemplaceParUnAvenant() throws Exception {
        // Arrange
        String commande = envoyee();
        action(commande + "/avenants", "\"2\"", conseiller, avenant("Hausse des présences", jeu.cout.poulet, "4"))
                .andExpect(status().isCreated());

        // Act
        evenements.publishEvent(new EnvoiBonAbandonne(new LocataireId(jeu.locataire()), UUID.fromString(commande), 0));

        // Assert
        envoyer(get(COMMANDES + "/" + commande), lectrice).andExpect(jsonPath("$.echecsEnvoi", hasSize(0)))
                .andExpect(jsonPath("$.version").value(3));
    }

    @Test
    void doitIgnorerLEchecDuCourrielDUnBonRemplaceParUnAvenant() throws Exception {
        // Arrange
        String commande = envoyee();
        action(commande + "/avenants", "\"2\"", conseiller, avenant("Hausse des présences", jeu.cout.poulet, "4"))
                .andExpect(status().isCreated());

        // Act
        sorts.echec(new LocataireId(jeu.locataire()), new SortEnvoiVue(UUID.fromString(commande), SortEnvoiVue.COURRIEL, 0,
                Instant.parse("2026-12-06T09:00:00Z")));

        // Assert
        envoyer(get(COMMANDES + "/" + commande), lectrice).andExpect(jsonPath("$.echecsEnvoi", hasSize(0)));
    }

    /** Envoi par API du bon {@code avenant} de la commande, programmé et en attente de son premier essai. */
    private void envoiEnAttente(String commande, int avenant) {
        proprietaire().sql("INSERT INTO integration.envoi_bon (locataire_id, id, fournisseur_id, commande_id, numero_commande, contenu, "
                + "etat, essais, prochain_essai, programme_le, avenant) VALUES (:t, :id, :f, :c, 'C-ESSAI', '{}', 'EN_ATTENTE', 0, now(), "
                + "now(), :a)").param("t", jeu.locataire()).param("id", UUID.randomUUID()).param("f", jeu.cout.nord)
                .param("c", UUID.fromString(commande)).param("a", avenant).update();
    }

    private String etatEnvoi(String commande, int avenant) {
        return proprietaire().sql("SELECT etat FROM integration.envoi_bon WHERE locataire_id = :t AND commande_id = :c AND avenant = :a")
                .param("t", jeu.locataire()).param("c", UUID.fromString(commande)).param("a", avenant).query(String.class).single();
    }

    private String envoyee() throws Exception {
        String commande = commande();
        action(commande + "/soumission", "\"0\"", chef).andExpect(status().isNoContent());
        action(commande + "/validation", "\"1\"", conseiller).andExpect(status().isNoContent());
        return commande;
    }

    private String commande() throws Exception {
        String demande = "{\"siteId\": \"" + jeu.cout.site + "\", \"fournisseurId\": \"" + jeu.cout.nord + "\", \"du\": \"" + jour(0)
                + "\", \"au\": \"" + jour(2) + "\", \"livraisonLe\": \"" + jour(0) + "\"}";
        ResultActions preparee = envoyer(post(COMMANDES), chef, demande).andExpect(status().isCreated());
        return JsonPath.read(preparee.andReturn().getResponse().getContentAsString(), "$.id");
    }

    /** Corps valide de l'action nommée ({@code {}} pour celles qui n'en ont pas). */
    private String corps(String nom) {
        return switch (nom) {
            case "annulation" -> "{\"motif\": \"Site fermé\"}";
            case "avenants" -> avenant("Hausse des présences", jeu.cout.poulet, "4");
            default -> "{}";
        };
    }

    private static String avenant(String motif, UUID denree, String quantite) {
        return "{\"motif\": \"" + motif + "\", \"lignes\": [{\"denreeId\": \"" + denree + "\", \"quantite\": " + quantite + "}]}";
    }

    private BigDecimal engage(String commande) {
        return proprietaire().sql("SELECT COALESCE(SUM(montant), 0) FROM finance.ecriture WHERE locataire_id = :t AND commande_id = :c "
                + "AND nature = 'ENGAGEMENT'").param("t", jeu.locataire()).param("c", UUID.fromString(commande)).query(BigDecimal.class)
                .single();
    }

    private String pdf(String commande) throws Exception {
        byte[] octets = envoyer(get(COMMANDES + "/" + commande + "/bon"), lectrice).andExpect(status().isOk()).andReturn().getResponse()
                .getContentAsByteArray();
        try (PDDocument document = Loader.loadPDF(octets)) {
            return new PDFTextStripper().getText(document);
        }
    }

    private String jour(int decalage) {
        return jeu.debut.plusDays(decalage).toString();
    }

    /** Action sur {@code commande/nom}, sur la version lue. */
    private ResultActions action(String cible, String version, String jeton) throws Exception {
        return envoyer(post(COMMANDES + "/" + cible).header(SI_CORRESPOND, version), jeton);
    }

    private ResultActions action(String cible, String version, String jeton, String corps) throws Exception {
        return envoyer(post(COMMANDES + "/" + cible).header(SI_CORRESPOND, version), jeton, corps);
    }

    private ResultActions envoyer(MockHttpServletRequestBuilder requete, String jeton) throws Exception {
        return mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, jeton));
    }

    private ResultActions envoyer(MockHttpServletRequestBuilder requete, String jeton, String corps) throws Exception {
        return mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON).content(corps));
    }
}
