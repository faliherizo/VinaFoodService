package ca.vinaitsolution.vinafoodservice.integration.api;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.evenement.BonDeCommandeEmis;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.doublure.CoutJeuEssai;
import ca.vinaitsolution.vinafoodservice.finance.domaine.evenement.DemandeCreditEmise;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.ServirEchangesComptablesDusCommande;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.ServirEchangesComptablesDusGestionnaire;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Connecteur financier de bout en bout sur PostgreSQL réel (VF-27, EF-56, ENF-04) : réglage sur la version lue, correspondances vers les
 * sites et fournisseurs du tenant, chargement manuel des budgets avec quarantaine, fraîcheur des données comptables à l'écran des
 * budgets, engagement et demande de crédit programmés à l'émission puis expédiés, relance ; refus par défaut et portée sur tout le
 * tenant. Stratégie de démonstration : aucun appel réseau. Données FICTIVES.
 */
class ConnecteurFinancierControllerTest extends IntegrationPostgres {

    private static final String FINANCIER = "/api/v1/integration/financier";
    private static final String CONNECTEUR = FINANCIER + "/connecteur";
    private static final String DEMONSTRATION = """
            {"protocole":"demonstration","capacites":["BUDGETS","FACTURES","PAIEMENTS","ENGAGEMENTS","DEMANDES"],
             "frequenceBudgetsHeures":24,"frequenceFacturesHeures":0,"actif":true}""";

    @Autowired
    private ApplicationEventPublisher evenements;

    @Autowired
    private ServirEchangesComptablesDusGestionnaire servir;

    private CoutJeuEssai jeu;
    private String administrateur;
    private String lecteur;

    @BeforeEach
    void preparer() {
        jeu = new CoutJeuEssai(proprietaire()).preparer();
        administrateur = Jetons.porteur(jeu.locataire, "integration.lire", "integration.connecter");
        lecteur = Jetons.porteur(jeu.locataire, "integration.lire", "finance.budget.lire");
        proprietaire().sql("""
                INSERT INTO organisation.partenaire (locataire_id, id, nature, code, nom)
                VALUES (:t, :id, 'PRESTATAIRE', 'CUISINE', 'Cuisine boréale')
                """).param("t", jeu.locataire).param("id", UUID.randomUUID()).update();
        proprietaire().sql("""
                INSERT INTO organisation.affectation_site (locataire_id, id, partenaire_id, installation_id, debut)
                SELECT :t, :id, p.id, :site, DATE '2020-01-01' FROM organisation.partenaire p
                 WHERE p.locataire_id = :t AND p.code = 'CUISINE'
                """).param("t", jeu.locataire).param("id", UUID.randomUUID()).param("site", jeu.site).update();
    }

    @Test
    void doitReglerLeConnecteurPuisChargerLesBudgetsEtMettreEnQuarantaineUnCentreInconnu() throws Exception {
        // Arrange
        envoyer(put(CONNECTEUR).header(HttpHeaders.IF_MATCH, "\"0\""), administrateur, DEMONSTRATION).andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ETAG, "\"1\""));
        correspondre("CENTRE_COUTS", "CC-DEMO-01", jeu.site).andExpect(status().isNoContent());

        // Act
        ResultActions chargement = envoyer(post(FINANCIER + "/chargements").param("type", "BUDGETS"), administrateur);

        // Assert
        String corps = chargement.andExpect(status().isOk()).andExpect(jsonPath("$.declenchement").value("MANUEL"))
                .andExpect(jsonPath("$.compteurs.importees").value(1)).andExpect(jsonPath("$.compteurs.rejetees").value(1))
                .andReturn().getResponse().getContentAsString();
        envoyer(get(FINANCIER + "/chargements/" + JsonPath.read(corps, "$.id") + "/rejets"), lecteur).andExpect(status().isOk())
                .andExpect(jsonPath("$.elements[0].reference").value("BUD-DEMO-X2026"))
                .andExpect(jsonPath("$.elements[0].motif").value("integration.comptable.centre-couts-inconnu"));
        envoyer(get("/api/v1/finance/budgets/references"), lecteur).andExpect(status().isOk())
                .andExpect(jsonPath("$.donneesComptables.connecteurActif").value(true))
                .andExpect(jsonPath("$.donneesComptables.dernierChargement").isString());
        envoyer(get(CONNECTEUR), lecteur).andExpect(status().isOk()).andExpect(jsonPath("$.reglage.protocole").value("demonstration"))
                .andExpect(jsonPath("$.fraicheur.dernierChargement").isString());
        envoyer(get(FINANCIER + "/chargements"), lecteur).andExpect(jsonPath("$.total").value(1));
    }

    @Test
    void doitReprendreLaQuarantaineParUnChargementCompletUneFoisLaCorrespondanceCorrigee() throws Exception {
        // Arrange
        envoyer(put(CONNECTEUR).header(HttpHeaders.IF_MATCH, "\"0\""), administrateur, DEMONSTRATION).andExpect(status().isOk());
        envoyer(post(FINANCIER + "/chargements").param("type", "BUDGETS"), administrateur).andExpect(status().isOk())
                .andExpect(jsonPath("$.compteurs.rejetees").value(2)).andExpect(jsonPath("$.complet").value(false));
        correspondre("CENTRE_COUTS", "CC-DEMO-01", jeu.site).andExpect(status().isNoContent());
        envoyer(post(FINANCIER + "/chargements").param("type", "BUDGETS"), administrateur).andExpect(status().isOk())
                .andExpect(jsonPath("$.compteurs.lues").value(0));

        // Act
        ResultActions complet = envoyer(post(FINANCIER + "/chargements").param("type", "BUDGETS").param("complet", "true"), administrateur);

        // Assert
        complet.andExpect(status().isOk()).andExpect(jsonPath("$.complet").value(true)).andExpect(jsonPath("$.compteurs.importees").value(1))
                .andExpect(jsonPath("$.compteurs.rejetees").value(1));
        envoyer(get(FINANCIER + "/chargements"), lecteur).andExpect(jsonPath("$.elements[0].complet").value(true));
    }

    @Test
    void doitRefuserUnArticleVersUneDenreeInexistante() throws Exception {
        // Act
        ResultActions refus = correspondre("ARTICLE", "MAT-INCONNU", UUID.randomUUID());

        // Assert
        refus.andExpect(status().isUnprocessableContent()).andExpect(jsonPath("$.code").value("integration.comptable.objet-interne-inconnu"));
        envoyer(get(FINANCIER + "/correspondances").param("type", "ARTICLE"), lecteur).andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void doitMettreEnQuarantaineUneFactureDUneCommandeInconnue() throws Exception {
        // Arrange
        envoyer(put(CONNECTEUR).header(HttpHeaders.IF_MATCH, "\"0\""), administrateur, DEMONSTRATION).andExpect(status().isOk());
        correspondre("FOURNISSEUR", "FRN-DEMO-01", jeu.nord).andExpect(status().isNoContent());
        correspondre("ARTICLE", "MAT-DEMO-01", jeu.poulet).andExpect(status().isNoContent());

        // Act
        ResultActions chargement = envoyer(post(FINANCIER + "/chargements").param("type", "FACTURES"), administrateur);

        // Assert
        chargement.andExpect(status().isOk()).andExpect(jsonPath("$.compteurs.lues").value(1))
                .andExpect(jsonPath("$.compteurs.rejetees").value(1));
    }

    @Test
    void doitProgrammerLEngagementEtLaDemandeDeCreditPuisLesExpedier() throws Exception {
        // Arrange
        envoyer(put(CONNECTEUR).header(HttpHeaders.IF_MATCH, "\"0\""), administrateur, DEMONSTRATION).andExpect(status().isOk());
        correspondre("CENTRE_COUTS", "CC-DEMO-01", jeu.site).andExpect(status().isNoContent());
        correspondre("FOURNISSEUR", "FRN-DEMO-01", jeu.nord).andExpect(status().isNoContent());
        UUID commande = commande();
        LocataireId locataire = new LocataireId(jeu.locataire);
        evenements.publishEvent(new BonDeCommandeEmis(locataire, commande, Optional.empty()));
        evenements.publishEvent(new BonDeCommandeEmis(locataire, commande, Optional.empty()));
        evenements.publishEvent(new DemandeCreditEmise(locataire, UUID.randomUUID(), "CR-2026-0301",
                new DemandeCreditEmise.Destinataire(jeu.nord, jeu.site), new DemandeCreditEmise.Somme(new BigDecimal("12.00"), "CAD"),
                Instant.parse("2026-12-01T16:30:00Z")));

        // Act
        servir.traiter(new ServirEchangesComptablesDusCommande(locataire));

        // Assert
        envoyer(get(FINANCIER + "/envois").param("etat", "ENVOYE"), lecteur).andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.elements[*].type").value(containsInAnyOrder("ENGAGEMENT", "DEMANDE_CREDIT")));
    }

    @Test
    void doitRelancerUnEnvoiAbandonneEtRefuserUnEnvoiInconnu() throws Exception {
        // Arrange
        UUID envoi = UUID.randomUUID();
        proprietaire().sql("""
                        INSERT INTO integration.envoi_comptable (locataire_id, id, type, fait_id, reference, site_id, fournisseur_id,
                            date_effet, montant, devise, etat, essais, dernier_code, programme_le)
                        VALUES (:l, :id, 'ENGAGEMENT', :f, 'C-2026-0302', :s, :n, DATE '2026-12-01', 10, 'CAD', 'ABANDONNE', 6,
                            'integration.echanges.reseau', now())""")
                .param("l", jeu.locataire).param("id", envoi).param("f", UUID.randomUUID()).param("s", jeu.site).param("n", jeu.nord)
                .update();

        // Act
        ResultActions relance = envoyer(post(FINANCIER + "/envois/" + envoi + "/relance"), administrateur);

        // Assert
        relance.andExpect(status().isNoContent());
        envoyer(get(FINANCIER + "/envois").param("etat", "EN_ATTENTE"), lecteur).andExpect(jsonPath("$.total").value(1));
        envoyer(post(FINANCIER + "/envois/" + UUID.randomUUID() + "/relance"), administrateur).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("integration.comptable.envoi-introuvable"));
    }

    @Test
    void doitEprouverLaConnexionEtOffrirLesReferentiels() throws Exception {
        // Arrange
        envoyer(put(CONNECTEUR).header(HttpHeaders.IF_MATCH, "\"0\""), administrateur, DEMONSTRATION).andExpect(status().isOk());

        // Act
        ResultActions essai = envoyer(post(CONNECTEUR + "/test"), administrateur);

        // Assert
        essai.andExpect(status().isOk()).andExpect(jsonPath("$.resultat").value("SUCCES"));
        envoyer(get(FINANCIER + "/protocoles"), lecteur).andExpect(jsonPath("$").value(contains("demonstration", "sap-btp-odata")));
        envoyer(get(FINANCIER + "/objets-internes").param("type", "CENTRE_COUTS"), lecteur).andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == '" + jeu.site + "')].id").value(contains(jeu.site.toString())));
        envoyer(get(FINANCIER + "/objets-internes").param("type", "FOURNISSEUR"), lecteur).andExpect(status().isOk());
        envoyer(get(FINANCIER + "/objets-internes").param("type", "COMPTE"), lecteur).andExpect(status().isBadRequest());
    }

    @Test
    void doitListerEtRetirerLesCorrespondances() throws Exception {
        // Arrange
        correspondre("CENTRE_COUTS", "CC100", jeu.site).andExpect(status().isNoContent());
        correspondre("FOURNISSEUR", "F100", jeu.nord).andExpect(status().isNoContent());

        // Act
        ResultActions retrait = envoyer(delete(FINANCIER + "/correspondances").param("type", "FOURNISSEUR").param("code", "F100"),
                administrateur);

        // Assert
        retrait.andExpect(status().isNoContent());
        envoyer(get(FINANCIER + "/correspondances"), lecteur).andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elements[0].code").value("CC100"));
        envoyer(get(FINANCIER + "/correspondances").param("type", "FOURNISSEUR"), lecteur).andExpect(jsonPath("$.total").value(0));
        envoyer(delete(FINANCIER + "/correspondances").param("type", "FOURNISSEUR").param("code", "F100"), administrateur)
                .andExpect(status().isNotFound());
        correspondre("CENTRE_COUTS", "CC200", UUID.randomUUID()).andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("integration.comptable.objet-interne-inconnu"));
    }

    @Test
    void doitRefuserParDefautHorsPorteeEtSansConnecteur() throws Exception {
        // Arrange
        String limite = Jetons.porteurLimite(jeu.locataire, jeu.site, "integration.lire", "integration.connecter");

        // Act
        ResultActions absent = envoyer(get(CONNECTEUR), lecteur);

        // Assert
        absent.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("integration.comptable.connecteur-introuvable"));
        envoyer(get(CONNECTEUR), Jetons.porteur(jeu.locataire, "finance.budget.lire")).andExpect(status().isForbidden());
        envoyer(put(CONNECTEUR).header(HttpHeaders.IF_MATCH, "\"0\""), lecteur, DEMONSTRATION).andExpect(status().isForbidden());
        envoyer(get(FINANCIER + "/envois"), limite).andExpect(status().isForbidden());
        envoyer(post(FINANCIER + "/chargements").param("type", "BUDGETS"), administrateur).andExpect(status().isNotFound());
        envoyer(get(FINANCIER + "/chargements/" + UUID.randomUUID() + "/rejets"), lecteur).andExpect(status().isNotFound());
        envoyer(put(CONNECTEUR).header(HttpHeaders.IF_MATCH, "\"0\""), administrateur, """
                {"protocole":"sap-btp-odata","adresse":"https://api.comptable-fictif.example/odata","jeton":
                 "https://api.comptable-fictif.example/token","secret":"comptable-essai","capacites":["BUDGETS"],"actif":true}""")
                .andExpect(status().isBadRequest());
    }

    private UUID commande() {
        UUID id = UUID.randomUUID();
        proprietaire().sql("""
                INSERT INTO approvisionnement.commande (locataire_id, id, numero, site_id, fournisseur_id, periode_du, periode_au,
                                                        livraison_le, etat, version, prepare_par, prepare_le, modifie_par, modifie_le,
                                                        envoyee_le)
                VALUES (:t, :id, 'C-2026-0301', :site, :f, DATE '2026-11-30', DATE '2026-12-06', DATE '2026-11-30', 'ENVOYEE', 2, 'essai',
                        now(), 'essai', now(), now())
                """).param("t", jeu.locataire).param("id", id).param("site", jeu.site).param("f", jeu.nord).update();
        proprietaire().sql("""
                INSERT INTO approvisionnement.ligne_commande (locataire_id, commande_id, denree_id, denree_nom, unite_id, article_id,
                                                              code_produit, format, facteur, besoin_menus, stock, en_attente, proposee,
                                                              commandee, prix)
                VALUES (:t, :c, :d, 'Poitrine de poulet', :kg, :a, 'N-44120', 'Caisse de 18', 18, 50, 0, 0, 3, 3, 88)
                """).param("t", jeu.locataire).param("c", id).param("d", jeu.poulet).param("kg", jeu.kg).param("a", jeu.pouletNord)
                .update();
        return id;
    }

    private ResultActions correspondre(String type, String code, UUID interne) throws Exception {
        return envoyer(put(FINANCIER + "/correspondances"), administrateur, """
                {"type":"%s","code":"%s","interne":"%s"}""".formatted(type, code, interne));
    }

    private ResultActions envoyer(MockHttpServletRequestBuilder requete, String jeton) throws Exception {
        return mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, jeton));
    }

    private ResultActions envoyer(MockHttpServletRequestBuilder requete, String jeton, String corps) throws Exception {
        return mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON).content(corps));
    }
}
