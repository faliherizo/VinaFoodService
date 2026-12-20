package ca.vinaitsolution.vinafoodservice.approvisionnement.api;

import ca.vinaitsolution.vinafoodservice.approvisionnement.doublure.ApprovisionnementJeuEssai;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Réception d'une commande envoyée de bout en bout sur PostgreSQL réel (VF-10, EF-39 à EF-42) : bon de livraison, constats, retours,
 * substitution, attestation du chef, entrée en inventaire, demande de remboursement au canal du fournisseur et quantité en attente
 * soldée.
 */
class ReceptionsControllerTest extends IntegrationPostgres {

    private static final String RACINE = "/api/v1/approvisionnement";
    private static final String COMMANDES = RACINE + "/commandes";
    private static final String RECEPTIONS = RACINE + "/receptions";
    private static final String SI_CORRESPOND = "If-Match";

    private ApprovisionnementJeuEssai jeu;
    private String chef;
    private String conseiller;
    private String receveur;
    private String lectrice;
    private UUID motif;

    @BeforeEach
    void preparerLeTenant() {
        jeu = new ApprovisionnementJeuEssai(proprietaire()).preparer();
        chef = Jetons.porteur(jeu.locataire(), "approvisionnement.lire", "approvisionnement.ecrire");
        conseiller = Jetons.porteur(jeu.locataire(), "approvisionnement.lire", "approvisionnement.valider");
        receveur = Jetons.porteur(jeu.locataire(), "approvisionnement.lire", "approvisionnement.recevoir");
        lectrice = Jetons.porteur(jeu.locataire(), "approvisionnement.lire");
        motif = motifsDeRetour();
    }

    @Test
    void doitListerLesCommandesEnvoyeesARecevoir() throws Exception {
        // Arrange
        commande();
        String envoyee = envoyee();

        // Act
        ResultActions reponse = envoyer(get(RECEPTIONS).param("siteId", jeu.cout.site.toString()), lectrice);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elements[0].commande.id").value(envoyee))
                .andExpect(jsonPath("$.elements[0].etatReception").value("A_RECEVOIR"));
    }

    @Test
    void doitLireUneCommandeARecevoirAvecSesArticles() throws Exception {
        // Arrange
        String commande = envoyee();

        // Act
        ResultActions reponse = envoyer(get(reception(commande)), lectrice);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(header().string(HttpHeaders.ETAG, "\"0\""))
                .andExpect(jsonPath("$.etat").value("A_RECEVOIR"))
                .andExpect(jsonPath("$.articles", hasSize(2)))
                .andExpect(jsonPath("$.articles[?(@.denreeId == '" + jeu.cout.poulet + "')].prix").value(89.5))
                .andExpect(jsonPath("$.articles[?(@.denreeId == '" + jeu.cout.poulet + "')].facteur").value(18.0));
    }

    @Test
    void doitNAttendreQueLesLignesCommandees() throws Exception {
        // Arrange
        String commande = commande();
        envoyer(put(COMMANDES + "/" + commande + "/lignes/" + jeu.cout.lait).header(SI_CORRESPOND, "\"0\""), chef, "{\"quantite\": 0}")
                .andExpect(status().isNoContent());
        transition(commande, "soumission", "\"1\"", chef);
        transition(commande, "validation", "\"2\"", conseiller);

        // Act
        ResultActions reponse = envoyer(get(reception(commande)), lectrice);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.articles", hasSize(1)))
                .andExpect(jsonPath("$.articles[0].denreeId").value(jeu.cout.poulet.toString()));
    }

    @Test
    void doitRendreIntrouvableLaReceptionDUneCommandeNonEnvoyee() throws Exception {
        // Arrange
        String brouillon = commande();

        // Act
        ResultActions reponse = envoyer(get(reception(brouillon)), lectrice);

        // Assert
        reponse.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("approvisionnement.reception.introuvable"));
    }

    @Test
    void doitCommencerLaReceptionAvecLeBonDeLivraison() throws Exception {
        // Arrange
        String commande = envoyee();

        // Act
        ResultActions reponse = commencer(commande, "BL-88412", aujourdhui());

        // Assert
        reponse.andExpect(status().isCreated()).andExpect(header().string(HttpHeaders.ETAG, "\"0\""))
                .andExpect(header().string(HttpHeaders.LOCATION, COMMANDES + "/" + commande + "/reception"));
        envoyer(get(reception(commande)), lectrice).andExpect(jsonPath("$.etat").value("EN_COURS"))
                .andExpect(jsonPath("$.numeroBonLivraison").value("BL-88412"))
                .andExpect(jsonPath("$.commencee.par").isNotEmpty());
        envoyer(get(RECEPTIONS), lectrice).andExpect(jsonPath("$.elements[0].etatReception").value("EN_COURS"));
    }

    @Test
    void doitRefuserUneSecondeReception() throws Exception {
        // Arrange
        String commande = envoyee();
        commencer(commande, "BL-1", aujourdhui()).andExpect(status().isCreated());

        // Act
        ResultActions reponse = commencer(commande, "BL-2", aujourdhui());

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("approvisionnement.reception.deja-commencee"));
    }

    @Test
    void doitRefuserLaReceptionDUneCommandeNonEnvoyee() throws Exception {
        // Arrange
        String brouillon = commande();

        // Act
        ResultActions reponse = commencer(brouillon, "BL-1", aujourdhui());

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("approvisionnement.reception.commande-non-envoyee"));
    }

    @Test
    void doitExigerLeBonEtUneLivraisonPasseeOuDuJour() throws Exception {
        // Arrange
        String commande = envoyee();

        // Act
        ResultActions reponse = envoyer(post(reception(commande)), receveur, "{\"livreeLe\": \"" + aujourdhui().plusDays(1) + "\"}");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[*].champ").value(
                containsInAnyOrder("numeroBonLivraison", "livreeLe")));
    }

    @Test
    void doitRefuserLaReceptionSansPermissionDeRecevoir() throws Exception {
        // Arrange
        String commande = envoyee();

        // Act
        ResultActions reponse = envoyer(post(reception(commande)), chef, bon("BL-1", aujourdhui()));

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitConstaterUnArticleSurLaVersionLue() throws Exception {
        // Arrange
        String commande = commencee();

        // Act
        ResultActions reponse = constater(commande, jeu.cout.poulet, "\"0\"", "{\"quantiteLivree\": 1, \"estConforme\": false, "
                + "\"motifRetourId\": \"" + motif + "\", \"quantiteRetournee\": 0.5}");

        // Assert
        reponse.andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"1\""));
        String poulet = "$.articles[?(@.denreeId == '" + jeu.cout.poulet + "')].constat";
        envoyer(get(reception(commande)), lectrice).andExpect(jsonPath(poulet + ".quantiteAcceptee").value(0.5))
                .andExpect(jsonPath(poulet + ".ecart").value("EXACT"))
                .andExpect(jsonPath(poulet + ".motifRetourId").value(motif.toString()))
                .andExpect(jsonPath("$.montantRetours").value(44.75));
    }

    @Test
    void doitExigerLaVersionLuePourConstater() throws Exception {
        // Arrange
        String commande = commencee();

        // Act
        ResultActions reponse = envoyer(put(reception(commande) + "/lignes/" + jeu.cout.poulet), receveur, "{\"quantiteLivree\": 1}");

        // Assert
        reponse.andExpect(status().isPreconditionRequired());
    }

    @Test
    void doitRefuserUnConstatSurUneVersionPerimee() throws Exception {
        // Arrange
        String commande = commencee();
        constater(commande, jeu.cout.poulet, "\"0\"", "{\"quantiteLivree\": 1}").andExpect(status().isNoContent());

        // Act
        ResultActions reponse = constater(commande, jeu.cout.poulet, "\"0\"", "{\"quantiteLivree\": 2}");

        // Assert
        reponse.andExpect(status().isConflict());
    }

    @Test
    void doitExigerUnMotifPourUneNonConformite() throws Exception {
        // Arrange
        String commande = commencee();

        // Act
        ResultActions reponse = constater(commande, jeu.cout.poulet, "\"0\"", "{\"quantiteLivree\": 1, \"estConforme\": false, "
                + "\"quantiteRetournee\": 1}");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].code").value("approvisionnement.reception.motif-requis"));
    }

    @Test
    void doitRefuserUnMotifHorsDuCatalogueDesigne() throws Exception {
        // Arrange
        String commande = commencee();

        // Act
        ResultActions reponse = constater(commande, jeu.cout.poulet, "\"0\"", "{\"quantiteLivree\": 1, \"estConforme\": false, "
                + "\"motifRetourId\": \"" + UUID.randomUUID() + "\", \"quantiteRetournee\": 1}");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].code").value("approvisionnement.reception.motif-inconnu"));
    }

    @Test
    void doitRefuserUnRetourSuperieurALaLivraisonEtUneQuantiteInvalide() throws Exception {
        // Arrange
        String commande = commencee();

        // Act
        ResultActions reponse = constater(commande, jeu.cout.poulet, "\"0\"", "{\"quantiteLivree\": -1}");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("quantiteLivree"));
        constater(commande, jeu.cout.poulet, "\"0\"", "{\"quantiteLivree\": 1, \"estConforme\": false, \"motifRetourId\": \"" + motif
                + "\", \"quantiteRetournee\": 2}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].code").value("approvisionnement.reception.retour-superieur"));
    }

    @Test
    void doitConserverLeNumeroDeLotDuFournisseurInscritAuConstat() throws Exception {
        // Arrange
        String commande = commencee();

        // Act
        ResultActions reponse = constater(commande, jeu.cout.poulet, "\"0\"", "{\"quantiteLivree\": 1, \"numeroLot\": \" L-2611/b \"}");

        // Assert
        reponse.andExpect(status().isNoContent());
        String poulet = "$.articles[?(@.denreeId == '" + jeu.cout.poulet + "')].constat";
        envoyer(get(reception(commande)), lectrice).andExpect(jsonPath(poulet + ".numeroLot").value("L-2611/b"));
    }

    @Test
    void doitRefuserUnNumeroDeLotDuFournisseurHorsDeSaForme() throws Exception {
        // Arrange
        String commande = commencee();

        // Act
        ResultActions reponse = constater(commande, jeu.cout.poulet, "\"0\"", "{\"quantiteLivree\": 1, \"numeroLot\": \"#L-2611\"}");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("numeroLot"))
                .andExpect(jsonPath("$.erreurs[0].code").value("approvisionnement.reception.lot-invalide"));
    }

    @Test
    void doitRendreIntrouvableLeConstatDUneDenreeNonCommandee() throws Exception {
        // Arrange
        String commande = commencee();

        // Act
        ResultActions reponse = constater(commande, UUID.randomUUID(), "\"0\"", "{\"quantiteLivree\": 1}");

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void doitRefuserDAttesterAvantDAvoirToutConstate() throws Exception {
        // Arrange
        String commande = commencee();
        constater(commande, jeu.cout.poulet, "\"0\"", "{\"quantiteLivree\": 1}").andExpect(status().isNoContent());

        // Act
        ResultActions reponse = attester(commande, "\"1\"", true);

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("approvisionnement.reception.articles-a-constater"));
    }

    @Test
    void doitExigerLAttestationExpresseDuChef() throws Exception {
        // Arrange
        String commande = commencee();

        // Act
        ResultActions reponse = attester(commande, "\"0\"", false);

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].code").value("approvisionnement.reception.attestation-requise"));
    }

    @Test
    void doitMettreEnInventaireEtDemanderLeRemboursementALAttestation() throws Exception {
        // Arrange
        reglerCanal("commandes@nord.example");
        String commande = commencee();
        constater(commande, jeu.cout.poulet, "\"0\"", "{\"quantiteLivree\": 1, \"estConforme\": false, \"motifRetourId\": \"" + motif
                + "\", \"quantiteRetournee\": 1}").andExpect(status().isNoContent());
        constater(commande, jeu.cout.lait, "\"1\"", "{\"quantiteLivree\": 1, \"peremptionLe\": \"" + aujourdhui().plusDays(10) + "\", "
                + "\"numeroLot\": \"L-2611\", \"substitution\": {\"description\": \"Lait 1 %\", \"prix\": 24, \"estAcceptee\": true}}").andExpect(status().isNoContent());

        // Act
        ResultActions reponse = attester(commande, "\"2\"", true);

        // Assert
        reponse.andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"3\""));
        envoyer(get(reception(commande)), lectrice).andExpect(jsonPath("$.etat").value("ATTESTEE"))
                .andExpect(jsonPath("$.attestee.par").isNotEmpty())
                .andExpect(jsonPath("$.remboursement.numero").value(matchesPattern("R-\\d{4}-0001")))
                .andExpect(jsonPath("$.remboursement.montant").value(89.5))
                .andExpect(jsonPath("$.remboursement.retours[0].denreeId").value(jeu.cout.poulet.toString()));
        List<Map<String, Object>> mouvements = proprietaire().sql("SELECT denree_id, nature, quantite, cout_unitaire, origine_type "
                + "FROM inventaire.mouvement WHERE locataire_id = :t").param("t", jeu.locataire()).query().listOfRows();
        assertThat(mouvements).singleElement().satisfies(mouvement -> {
            assertThat(mouvement).containsEntry("denree_id", jeu.cout.lait).containsEntry("nature", "ENTREE")
                    .containsEntry("origine_type", "RECEPTION");
            assertThat((BigDecimal) mouvement.get("cout_unitaire")).isPositive();
        });
        assertThat(proprietaire().sql("SELECT numero FROM inventaire.lot WHERE locataire_id = :t").param("t", jeu.locataire())
                .query(String.class).list()).containsExactly("L-2611");
        assertThat(proprietaire().sql("SELECT destinataire FROM notification.notification WHERE locataire_id = :t "
                + "AND type = 'DEMANDE_REMBOURSEMENT'").param("t", jeu.locataire()).query(String.class).list())
                .containsExactly("commandes@nord.example");
    }

    @Test
    void doitSolderLaQuantiteEnAttenteEtTenirLeStockApresLAttestation() throws Exception {
        // Arrange
        String commande = commencee();
        constater(commande, jeu.cout.poulet, "\"0\"", "{\"quantiteLivree\": 1}").andExpect(status().isNoContent());
        constater(commande, jeu.cout.lait, "\"1\"", "{\"quantiteLivree\": 0}").andExpect(status().isNoContent());
        attester(commande, "\"2\"", true).andExpect(status().isNoContent());

        // Act
        ResultActions reponse = envoyer(get(RACINE + "/sites/" + jeu.cout.site + "/besoins").param("du", jour(0)).param("au", jour(2)),
                lectrice);

        // Assert
        String poulet = "$.besoins[?(@.denreeId == '" + jeu.cout.poulet + "')]";
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.estStockTenu").value(true))
                .andExpect(jsonPath(poulet + ".enAttente").value(0.0))
                .andExpect(jsonPath(poulet + ".stock").value(18.0))
                .andExpect(jsonPath(poulet + ".net").value(0.0));
        assertThat(proprietaire().sql("SELECT count(*) FROM notification.notification WHERE locataire_id = :t "
                + "AND type = 'DEMANDE_REMBOURSEMENT'").param("t", jeu.locataire()).query(Long.class).single()).isZero();
    }

    @Test
    void doitFigerLaReceptionAttestee() throws Exception {
        // Arrange
        String commande = commencee();
        constater(commande, jeu.cout.poulet, "\"0\"", "{\"quantiteLivree\": 1}").andExpect(status().isNoContent());
        constater(commande, jeu.cout.lait, "\"1\"", "{\"quantiteLivree\": 1}").andExpect(status().isNoContent());
        attester(commande, "\"2\"", true).andExpect(status().isNoContent());

        // Act
        ResultActions reponse = constater(commande, jeu.cout.poulet, "\"3\"", "{\"quantiteLivree\": 2}");

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("approvisionnement.reception.attestee"));
    }

    @Test
    void doitRendreIntrouvableLaReceptionNonCommencee() throws Exception {
        // Arrange
        String commande = envoyee();

        // Act
        ResultActions reponse = constater(commande, jeu.cout.poulet, "\"0\"", "{\"quantiteLivree\": 1}");

        // Assert
        reponse.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("approvisionnement.reception.introuvable"));
    }

    @Test
    void doitMontrerAuFournisseurLaReceptionDeSesBonsSansLuiPermettreDeConstater() throws Exception {
        // Arrange
        String commande = commencee();
        String fournisseur = rattache(jeu.cout.nord);

        // Act
        ResultActions reponse = envoyer(get(reception(commande)), fournisseur);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.etat").value("EN_COURS"));
        constaterPar(fournisseur, commande, jeu.cout.poulet, "{\"quantiteLivree\": 1}").andExpect(status().isForbidden());
        envoyer(get(RECEPTIONS), fournisseur).andExpect(jsonPath("$.total").value(1));
    }

    @Test
    void doitRendreIntrouvableLaReceptionDUnAutreTenantOuHorsPortee() throws Exception {
        // Arrange
        String commande = commencee();
        String etranger = Jetons.porteur(UUID.randomUUID(), "approvisionnement.lire", "approvisionnement.recevoir");
        String ailleurs = Jetons.porteurLimite(jeu.locataire(), jeu.cout.autreSite, "approvisionnement.lire", "approvisionnement.recevoir");

        // Act
        ResultActions reponse = envoyer(get(reception(commande)), etranger);

        // Assert
        reponse.andExpect(status().isNotFound());
        constaterPar(ailleurs, commande, jeu.cout.poulet, "{\"quantiteLivree\": 1}").andExpect(status().isNotFound());
        envoyer(get(RECEPTIONS), ailleurs).andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void doitDonnerLesMotifsDeRetourDuCatalogueDesigne() throws Exception {
        // Act
        ResultActions reponse = envoyer(get(RECEPTIONS + "/references"), lectrice);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.motifsRetour", hasSize(1)))
                .andExpect(jsonPath("$.motifsRetour[0].id").value(motif.toString()))
                .andExpect(jsonPath("$.motifsRetour[0].code").value("MAUVAISE_QUALITE"))
                .andExpect(jsonPath("$.motifsRetour[0].estEnVigueur").value(true));
    }

    private UUID motifsDeRetour() {
        UUID catalogue = UUID.randomUUID();
        UUID valeur = UUID.randomUUID();
        proprietaire().sql("INSERT INTO referentiel.catalogue (locataire_id, id, code, libelles) VALUES (:t, :c, 'MOTIFS_RETOUR', "
                + "CAST('{\"fr-CA\": \"Motifs de retour\"}' AS jsonb))").param("t", jeu.locataire()).param("c", catalogue).update();
        proprietaire().sql("INSERT INTO referentiel.valeur_catalogue (locataire_id, id, catalogue_id, code, libelles, ordre, effet_du) "
                        + "VALUES (:t, :id, :c, 'MAUVAISE_QUALITE', CAST('{\"fr-CA\": \"Mauvaise qualité\"}' AS jsonb), 1, DATE '2000-01-01')")
                .param("t", jeu.locataire()).param("id", valeur).param("c", catalogue).update();
        proprietaire().sql("INSERT INTO referentiel.designation_catalogue (locataire_id, role, catalogue_id) "
                + "VALUES (:t, 'approvisionnement.motifs-retour', :c)").param("t", jeu.locataire()).param("c", catalogue).update();
        return valeur;
    }

    private String commencee() throws Exception {
        String commande = envoyee();
        commencer(commande, "BL-1", aujourdhui()).andExpect(status().isCreated());
        return commande;
    }

    private String envoyee() throws Exception {
        String commande = commande();
        transition(commande, "soumission", "\"0\"", chef);
        transition(commande, "validation", "\"1\"", conseiller);
        return commande;
    }

    private String commande() throws Exception {
        String demande = "{\"siteId\": \"" + jeu.cout.site + "\", \"fournisseurId\": \"" + jeu.cout.nord + "\", \"du\": \"" + jour(0)
                + "\", \"au\": \"" + jour(2) + "\", \"livraisonLe\": \"" + jour(0) + "\"}";
        return JsonPath.read(envoyer(post(COMMANDES), chef, demande).andExpect(status().isCreated()).andReturn().getResponse()
                .getContentAsString(), "$.id");
    }

    private void transition(String commande, String action, String version, String jeton) throws Exception {
        envoyer(post(COMMANDES + "/" + commande + "/" + action).header(SI_CORRESPOND, version), jeton).andExpect(status().isNoContent());
    }

    private void reglerCanal(String courriel) throws Exception {
        String configuratrice = Jetons.porteur(jeu.locataire(), "approvisionnement.lire", "approvisionnement.configurer");
        envoyer(put(RACINE + "/fournisseurs/" + jeu.cout.nord + "/canal").header(SI_CORRESPOND, "\"0\""), configuratrice,
                "{\"courriel\": \"" + courriel + "\"}").andExpect(status().isNoContent());
    }

    private ResultActions commencer(String commande, String numero, LocalDate livreeLe) throws Exception {
        return envoyer(post(reception(commande)), receveur, bon(numero, livreeLe));
    }

    private ResultActions constater(String commande, UUID denree, String version, String corps) throws Exception {
        return envoyer(put(reception(commande) + "/lignes/" + denree).header(SI_CORRESPOND, version), receveur, corps);
    }

    /** Constat sur la version initiale, par le porteur donné. */
    private ResultActions constaterPar(String jeton, String commande, UUID denree, String corps) throws Exception {
        return envoyer(put(reception(commande) + "/lignes/" + denree).header(SI_CORRESPOND, "\"0\""), jeton, corps);
    }

    private ResultActions attester(String commande, String version, boolean atteste) throws Exception {
        return envoyer(post(reception(commande) + "/attestation").header(SI_CORRESPOND, version), receveur, "{\"atteste\": " + atteste + "}");
    }

    private String rattache(UUID fournisseur) {
        String jeton = Jetons.porteur(jeu.locataire(), "approvisionnement.lire", "tarification.lire");
        proprietaire().sql("INSERT INTO identite.appartenance_organisation (locataire_id, utilisateur_id, partenaire_id) "
                        + "SELECT locataire_id, id, :p FROM identite.utilisateur WHERE locataire_id = :l AND sujet = :s")
                .param("l", jeu.locataire()).param("p", fournisseur).param("s", Jetons.sujet("approvisionnement.lire", "tarification.lire"))
                .update();
        return jeton;
    }

    private static String bon(String numero, LocalDate livreeLe) {
        return "{\"numeroBonLivraison\": \"" + numero + "\", \"livreeLe\": \"" + livreeLe + "\"}";
    }

    private static String reception(String commande) {
        return COMMANDES + "/" + commande + "/reception";
    }

    private static LocalDate aujourdhui() {
        return LocalDate.now(Jetons.FUSEAU_TENANT);
    }

    private String jour(int decalage) {
        return jeu.debut.plusDays(decalage).toString();
    }

    private ResultActions envoyer(MockHttpServletRequestBuilder requete, String jeton) throws Exception {
        return mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, jeton));
    }

    private ResultActions envoyer(MockHttpServletRequestBuilder requete, String jeton, String corps) throws Exception {
        return mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON).content(corps));
    }
}
