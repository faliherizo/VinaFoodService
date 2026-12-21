package ca.vinaitsolution.vinafoodservice.pilotage.api;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.doublure.CoutJeuEssai;
import ca.vinaitsolution.vinafoodservice.finance.application.port.PrixFacturesPublies;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.PrixFactureePublieVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresJoursSites;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.PrixFacturesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.PrixFacturePilotageVue;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Prix facturé hors du prix convenu de bout en bout sur PostgreSQL réel (VF-60, EF-63) : la facture saisie dans la finance est
 * rapprochée de la réception attestée (approvisionnement) et du prix convenu au contrat (tarification) par le port publié de la
 * finance, traduite par la couche anticorruption du pilotage, puis signalée avec ses facteurs sous les deux tolérances du tenant ;
 * tenant isolé (RLS), sites et jours respectés, lecture des prix facturés exigée.
 */
class PrixFacturesHorsConvenuControllerTest extends IntegrationPostgres {

    private static final String ANOMALIES = "/api/v1/pilotage/anomalies";
    private static final String TYPE = "PRIX_FACTURE_HORS_CONVENU";

    @Autowired
    private Horloge horloge;
    @Autowired
    private PrixFacturesPublies publies;
    @Autowired
    private PrixFacturesPilotage pilotage;

    private CoutJeuEssai jeu;
    private LocalDate hier;
    private String controleur;

    @BeforeEach
    void saisirUneFactureAuDessusDuPrixConvenu() throws Exception {
        jeu = new CoutJeuEssai(proprietaire()).preparer();
        hier = horloge.aujourdhui().minusDays(1);
        controleur = Jetons.porteur(jeu.locataire, "pilotage.anomalies.lire", "pilotage.anomalies.configurer", "finance.controle.lire",
                "finance.controle.saisir");
        proprietaire().sql("""
                INSERT INTO tarification.prix_convenu (locataire_id, contrat_id, article_id, rang, denree_id, code_produit, designation,
                                                       format, prix, tolerance)
                SELECT c.locataire_id, c.id, :article, 1, :denree, 'N-44120', 'Poitrine de poulet', 'Caisse de 18', 88.0000, 2.00
                FROM tarification.contrat c WHERE c.locataire_id = :t AND c.numero = 'CA-NORD'
                """).param("t", jeu.locataire).param("article", jeu.pouletNord).param("denree", jeu.poulet).update();
        attester(commande("C-2026-0201", jeu.poulet, jeu.pouletNord));
        commande("C-2026-0202", jeu.lait, jeu.laitNord);
        envoyer(post("/api/v1/finance/factures"), controleur, facture("F-90001", "C-2026-0201", jeu.poulet, "99"))
                .andExpect(status().isCreated());
        envoyer(post("/api/v1/finance/factures"), controleur, facture("F-90002", "C-2026-0202", jeu.lait, "30"))
                .andExpect(status().isCreated());
    }

    private UUID commande(String numero, UUID denree, UUID article) {
        UUID id = UUID.randomUUID();
        proprietaire().sql("""
                INSERT INTO approvisionnement.commande (locataire_id, id, numero, site_id, fournisseur_id, periode_du, periode_au,
                                                        livraison_le, etat, version, prepare_par, prepare_le, modifie_par, modifie_le,
                                                        envoyee_le)
                VALUES (:t, :id, :numero, :site, :f, :jour, :jour, :jour, 'ENVOYEE', 2, 'essai', now(), 'essai', now(), now())
                """).param("t", jeu.locataire).param("id", id).param("numero", numero).param("site", jeu.site).param("f", jeu.nord)
                .param("jour", hier).update();
        proprietaire().sql("""
                INSERT INTO approvisionnement.ligne_commande (locataire_id, commande_id, denree_id, denree_nom, unite_id, article_id,
                                                              code_produit, format, facteur, besoin_menus, stock, en_attente, proposee,
                                                              commandee, prix)
                VALUES (:t, :c, :d, 'Poitrine de poulet', :kg, :a, 'N-44120', 'Caisse de 18', 18, 50, 0, 0, 3, 3, 88)
                """).param("t", jeu.locataire).param("c", id).param("d", denree).param("kg", jeu.kg).param("a", article).update();
        return id;
    }

    private void attester(UUID commande) {
        UUID reception = UUID.randomUUID();
        proprietaire().sql("""
                INSERT INTO approvisionnement.reception (locataire_id, id, commande_id, bon_livraison, livree_le, etat, version,
                                                         commencee_par, commencee_le, modifie_par, modifie_le)
                VALUES (:t, :id, :c, 'BL-1', :jour, 'EN_COURS', 0, 'essai', now(), 'essai', now())
                """).param("t", jeu.locataire).param("id", reception).param("c", commande).param("jour", hier).update();
        proprietaire().sql("""
                INSERT INTO approvisionnement.constat_reception (locataire_id, reception_id, denree_id, rang, quantite_livree,
                                                                 quantite_retournee, saisi_par, saisi_le)
                VALUES (:t, :r, :d, 1, 3, 0, 'essai', now())
                """).param("t", jeu.locataire).param("r", reception).param("d", jeu.poulet).update();
        proprietaire().sql("""
                UPDATE approvisionnement.reception SET etat = 'ATTESTEE', version = 1, attestee_par = 'essai', attestee_le = now()
                WHERE locataire_id = :t AND id = :id
                """).param("t", jeu.locataire).param("id", reception).update();
    }

    private String facture(String numero, String commande, UUID denree, String prix) {
        return """
                {"numero": "%s", "dateFacture": "%s", "commandeNumero": "%s",
                 "lignes": [{"denreeId": "%s", "quantiteFacturee": 3, "prixFacture": %s}]}
                """.formatted(numero, hier, commande, denree, prix);
    }

    private ResultActions anomalies(String jeton) throws Exception {
        return envoyer(get(ANOMALIES).param("type", TYPE).param("depuis", hier.toString()), jeton);
    }

    @Test
    void doitPublierLaSeuleLigneRapprocheeDUnPrixConvenuDansSonTenant() {
        // Arrange
        LocataireId locataire = new LocataireId(jeu.locataire);
        PrixFacturesPublies.Demande demande = new PrixFacturesPublies.Demande(Set.of(jeu.site, jeu.autreSite), hier, hier);

        // Act
        Map<UUID, List<PrixFactureePublieVue>> lues = publies.lignes(locataire, demande);

        // Assert
        assertThat(lues).containsOnlyKeys(jeu.site);
        assertThat(lues.get(jeu.site)).singleElement().satisfies(ligne -> {
            assertThat(ligne.facture().numero()).isEqualTo("F-90001");
            assertThat(ligne.facture().commandeNumero()).isEqualTo("C-2026-0201");
            assertThat(ligne.facture().livreeLe()).isEqualTo(hier);
            assertThat(ligne.denreeId()).isEqualTo(jeu.poulet);
            assertThat(ligne.prix().facture()).isEqualByComparingTo("99");
            assertThat(ligne.prix().convenu()).isEqualByComparingTo("88");
            assertThat(ligne.prix().toleranceAccord()).isEqualByComparingTo("2");
            assertThat(ligne.prix().accord()).isEqualTo("CA-NORD");
        });
        assertThat(publies.lignes(new LocataireId(UUID.randomUUID()), demande)).isEmpty();
        assertThat(publies.lignes(locataire, new PrixFacturesPublies.Demande(Set.of(jeu.autreSite), hier, hier))).isEmpty();
        assertThat(publies.lignes(locataire, new PrixFacturesPublies.Demande(Set.of(jeu.site), hier.minusDays(9), hier.minusDays(2))))
                .isEmpty();
        assertThat(pilotage.lignes(locataire, new CriteresJoursSites(Set.of(jeu.site), hier, hier)).get(jeu.site))
                .extracting(PrixFacturePilotageVue::cle).singleElement().asString().endsWith("|" + jeu.poulet);
    }

    @Test
    void doitSignalerLePrixFactureHorsDuPrixConvenuAvecSesFacteurs() throws Exception {
        // Act
        ResultActions reponse = anomalies(controleur);

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$.indisponibles", hasSize(0)))
                .andExpect(jsonPath("$.anomalies.elements", hasSize(1)))
                .andExpect(jsonPath("$.anomalies.elements[0].type").value(TYPE))
                .andExpect(jsonPath("$.anomalies.elements[0].gravite").value("CRITIQUE"))
                .andExpect(jsonPath("$.anomalies.elements[0].objet.nature").value("FACTURE"))
                .andExpect(jsonPath("$.anomalies.elements[0].objet.nom").value("Poitrine de poulet"))
                .andExpect(jsonPath("$.anomalies.elements[0].jour").value(hier.toString()))
                .andExpect(jsonPath("$.anomalies.elements[0].lien.ecran").value("PRIX_FACTURES"))
                .andExpect(jsonPath("$.anomalies.elements[0].faussees", contains("RAPPORTS_COUTS")))
                .andExpect(jsonPath("$.anomalies.elements[0].facteurs[?(@.code == 'FACTURE')].valeur", contains("F-90001")))
                .andExpect(jsonPath("$.anomalies.elements[0].facteurs[?(@.code == 'ACCORD')].valeur", contains("CA-NORD")))
                .andExpect(jsonPath("$.anomalies.elements[0].facteurs[?(@.code == 'LIVREE_LE')].valeur", contains(hier.toString())))
                .andExpect(jsonPath("$.anomalies.elements[0].facteurs[?(@.code == 'PRIX_CONVENU')].valeur", contains("88")))
                .andExpect(jsonPath("$.anomalies.elements[0].facteurs[?(@.code == 'PRIX_FACTURE')].valeur", contains("99")))
                .andExpect(jsonPath("$.anomalies.elements[0].facteurs[?(@.code == 'ECART_POURCENTAGE')].valeur", contains("12.5")))
                .andExpect(jsonPath("$.anomalies.elements[0].facteurs[?(@.code == 'ECART_MONTANT')].valeur", contains("33")))
                .andExpect(jsonPath("$.anomalies.elements[0].facteurs[?(@.code == 'TOLERANCE_POURCENTAGE')].valeur", contains("2")));
    }

    @Test
    void doitTaireLePrixFactureSansSaLectureOuSousLaToleranceEnMontantDuTenant() throws Exception {
        // Arrange
        String sansFinance = Jetons.porteur(jeu.locataire, "pilotage.anomalies.lire", "production.lire");
        anomalies(sansFinance).andExpect(status().isOk()).andExpect(jsonPath("$.anomalies.total").value(0));

        // Act
        ResultActions remplacement = mvc.perform(put(ANOMALIES + "/parametres").header(HttpHeaders.AUTHORIZATION, controleur)
                .header(HttpHeaders.IF_MATCH, "\"0\"").contentType(MediaType.APPLICATION_JSON)
                .content("{\"reglages\": [{\"type\": \"" + TYPE + "\", \"actif\": true, \"seuil\": 2, \"fenetre\": 33}]}"));

        // Assert
        remplacement.andExpect(status().isNoContent());
        anomalies(controleur).andExpect(jsonPath("$.anomalies.total").value(0));
        mvc.perform(put(ANOMALIES + "/parametres").header(HttpHeaders.AUTHORIZATION, controleur).header(HttpHeaders.IF_MATCH, "\"1\"")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reglages\": [{\"type\": \"" + TYPE + "\", \"actif\": true, \"seuil\": 2, \"fenetre\": 10001}]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].champ").value("reglages[0].fenetre"))
                .andExpect(jsonPath("$.erreurs[0].code").value("pilotage.anomalies.montant-invalide"));
    }

    private ResultActions envoyer(MockHttpServletRequestBuilder requete, String jeton) throws Exception {
        return mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, jeton));
    }

    private ResultActions envoyer(MockHttpServletRequestBuilder requete, String jeton, String corps) throws Exception {
        return mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON).content(corps));
    }
}
