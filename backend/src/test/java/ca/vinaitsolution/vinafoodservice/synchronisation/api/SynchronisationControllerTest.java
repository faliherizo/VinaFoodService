package ca.vinaitsolution.vinafoodservice.synchronisation.api;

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

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Synchronisation de la tablette de bout en bout sur PostgreSQL réel (VF-15 ; EF-38, EF-58, ENF-15) : données d'un site, rejeu
 * idempotent des constats de réception et des comptes d'inventaire, conflits rendus et jamais écrasés, refus, isolement du tenant.
 */
class SynchronisationControllerTest extends IntegrationPostgres {

    private static final String LOTS = "/api/v1/synchronisation/lots";
    private static final String COMMANDES = "/api/v1/approvisionnement/commandes";
    private static final String[] TABLETTE = {"synchronisation.synchroniser", "approvisionnement.lire", "approvisionnement.recevoir",
        "inventaire.lire", "inventaire.ecrire"};

    private ApprovisionnementJeuEssai jeu;
    private String tablette;
    private String commande;
    private UUID prise;

    @BeforeEach
    void preparer() throws Exception {
        jeu = new ApprovisionnementJeuEssai(proprietaire()).preparer();
        tablette = Jetons.porteur(jeu.locataire(), TABLETTE);
        commande = commencee();
        prise = priseEnCours();
    }

    @Test
    void doitTelechargerLesDonneesDuSite() throws Exception {
        // Act
        ResultActions reponse = envoyer(get(paquet(jeu.cout.site)), tablette);

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$.site.nom").value("CAMP"))
                .andExpect(jsonPath("$.validite.dureeHeures").value(72))
                .andExpect(jsonPath("$.validite.valideJusquau", notNullValue()))
                .andExpect(jsonPath("$.receptions", hasSize(1)))
                .andExpect(jsonPath("$.receptions[0].commandeId").value(commande))
                .andExpect(jsonPath("$.receptions[0].numeroBonLivraison").value("BL-15"))
                .andExpect(jsonPath("$.receptions[0].version").value(0))
                .andExpect(jsonPath("$.receptions[0].articles", hasSize(2)))
                .andExpect(jsonPath("$.prise.id").value(prise.toString()))
                .andExpect(jsonPath("$.prise.lignes", hasSize(2)))
                .andExpect(jsonPath("$.prise.lignes[0].denreeNom").value("Farine tout usage"))
                .andExpect(jsonPath("$.prise.lignes[0].uniteId").value(jeu.cout.kg.toString()));
    }

    @Test
    void doitJoindreAChaqueArticleCeQueLAvisDeLivraisonAnnonce() throws Exception {
        // Arrange
        String code = proprietaire().sql("SELECT code_produit FROM approvisionnement.ligne_commande WHERE locataire_id = :t "
                + "AND commande_id = :c AND denree_id = :d").param("t", jeu.locataire()).param("c", UUID.fromString(commande))
                .param("d", jeu.cout.poulet).query(String.class).single();
        proprietaire().sql("INSERT INTO integration.avis_livraison (locataire_id, id, fournisseur_id, numero, commande_id, numero_commande, "
                + "site_id, nombre_lignes, lignes, recu_le) SELECT locataire_id, gen_random_uuid(), fournisseur_id, 'ASN-55', id, numero, "
                + "site_id, 1, :lignes, now() FROM approvisionnement.commande WHERE locataire_id = :t AND id = :c")
                .param("lignes", "[{\"code\":\"" + code + "\",\"quantite\":0.5,\"remplace\":null,\"lot\":\"L-2611\","
                        + "\"peremption\":\"2027-01-15\"}]").param("t", jeu.locataire()).param("c", UUID.fromString(commande)).update();
        String poulet = "$.receptions[0].articles[?(@.denreeId == '" + jeu.cout.poulet + "')].annonce";

        // Act
        ResultActions reponse = envoyer(get(paquet(jeu.cout.site)), tablette);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath(poulet + ".numeroAvis").value("ASN-55"))
                .andExpect(jsonPath(poulet + ".type").value("QUANTITE")).andExpect(jsonPath(poulet + ".quantite").value(0.5))
                .andExpect(jsonPath(poulet + ".lot").value("L-2611")).andExpect(jsonPath(poulet + ".peremptionLe").value("2027-01-15"))
                .andExpect(jsonPath("$.receptions[0].articles[?(@.denreeId == '" + jeu.cout.lait + "')].annonce.type")
                        .value("MANQUANT"));
    }

    @Test
    void doitRejouerLeLotDuFournisseurSaisiHorsLigne() throws Exception {
        // Arrange
        String operation = "{\"operationId\": \"" + UUID.randomUUID() + "\", \"type\": \"CONSTAT_RECEPTION\", \"saisieLe\": \""
                + Instant.now() + "\", \"constat\": {\"commandeId\": \"" + commande + "\", \"denreeId\": \"" + jeu.cout.poulet
                + "\", \"versionLue\": 0, \"quantiteLivree\": 1, \"peremptionLe\": \"2027-01-15\", \"numeroLot\": \"L-2611\"}}";

        // Act
        ResultActions reponse = envoyer(post(LOTS), tablette, lot(operation));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.resultats[0].statut").value("APPLIQUEE"));
        assertThat(proprietaire().sql("SELECT numero_lot FROM approvisionnement.constat_reception WHERE locataire_id = :t")
                .param("t", jeu.locataire()).query(String.class).single()).isEqualTo("L-2611");
        envoyer(post(LOTS), tablette, lot(operation.replace("L-2611", "#mal"))).andExpect(status().isOk())
                .andExpect(jsonPath("$.resultats[0].statut").value("DOUBLON"));
    }

    @Test
    void doitListerLesSitesDeLaPortee() throws Exception {
        // Arrange
        String limite = Jetons.porteurLimite(jeu.locataire(), jeu.cout.site, TABLETTE);

        // Act
        ResultActions reponse = envoyer(get("/api/v1/synchronisation/sites"), limite);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(jeu.cout.site.toString())).andExpect(jsonPath("$[0].nom").value("CAMP"));
        envoyer(get("/api/v1/synchronisation/sites"), tablette).andExpect(jsonPath("$", hasSize(3)));
    }

    @Test
    void doitAppliquerLaDureeDuTenantEtNeJoindreQueCeQueLaPersonnePeutSaisir() throws Exception {
        // Arrange
        proprietaire().sql("INSERT INTO synchronisation.parametres (locataire_id, duree_hors_ligne_heures, version, modifie_le) VALUES (:t, 24, 1, now())")
                .param("t", jeu.locataire()).update();
        String compteur = Jetons.porteur(jeu.locataire(), "synchronisation.synchroniser", "inventaire.ecrire");

        // Act
        ResultActions reponse = envoyer(get(paquet(jeu.cout.site)), compteur);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.validite.dureeHeures").value(24))
                .andExpect(jsonPath("$.receptions", hasSize(0))).andExpect(jsonPath("$.motifsRetour", hasSize(0)))
                .andExpect(jsonPath("$.prise.id").value(prise.toString()));
    }

    @Test
    void doitRendreIntrouvableUnSiteHorsPorteeOuInconnu() throws Exception {
        // Arrange
        String limite = Jetons.porteurLimite(jeu.locataire(), jeu.cout.autreSite, TABLETTE);

        // Act
        ResultActions horsPortee = envoyer(get(paquet(jeu.cout.site)), limite);

        // Assert
        horsPortee.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("synchronisation.site.introuvable"));
        envoyer(get(paquet(UUID.randomUUID())), tablette).andExpect(status().isNotFound());
        envoyer(get(paquet(jeu.cout.site)), Jetons.porteur(UUID.randomUUID(), TABLETTE)).andExpect(status().isNotFound());
    }

    @Test
    void doitRefuserSansLaPermissionDeSynchroniser() throws Exception {
        // Arrange
        String sansSynchronisation = Jetons.porteur(jeu.locataire(), "approvisionnement.recevoir", "inventaire.ecrire");

        // Act
        ResultActions reponse = envoyer(get(paquet(jeu.cout.site)), sansSynchronisation);

        // Assert
        reponse.andExpect(status().isForbidden());
        envoyer(post(LOTS), sansSynchronisation, lot(constat(UUID.randomUUID(), 0, "5"))).andExpect(status().isForbidden());
    }

    @Test
    void doitAppliquerUnConstatPuisLeRendreDoublonAuRejeu() throws Exception {
        // Arrange
        UUID cle = UUID.randomUUID();
        envoyer(post(LOTS), tablette, lot(constat(cle, 0, "4.5"))).andExpect(status().isOk())
                .andExpect(jsonPath("$.resultats[0].statut").value("APPLIQUEE")).andExpect(jsonPath("$.resultats[0].version").value(1));

        // Act
        ResultActions rejeu = envoyer(post(LOTS), tablette, lot(constat(cle, 0, "4.5")));

        // Assert
        rejeu.andExpect(status().isOk()).andExpect(jsonPath("$.resultats[0].operationId").value(cle.toString()))
                .andExpect(jsonPath("$.resultats[0].statut").value("DOUBLON"));
        assertThat(proprietaire().sql("SELECT count(*) FROM approvisionnement.constat_reception WHERE locataire_id = :t")
                .param("t", jeu.locataire()).query(Long.class).single()).isEqualTo(1);
        envoyer(get(paquet(jeu.cout.site)), tablette).andExpect(jsonPath("$.receptions[0].version").value(1))
                .andExpect(jsonPath("$.receptions[0].articles[?(@.denreeId == '" + jeu.cout.poulet + "')].livree").value(4.5));
    }

    @Test
    void doitRendreEnConflitUnConstatSurUneVersionDepassee() throws Exception {
        // Arrange
        String collegue = Jetons.porteur(jeu.locataire(), "approvisionnement.lire", "approvisionnement.recevoir");
        envoyer(put(COMMANDES + "/" + commande + "/reception/lignes/" + jeu.cout.poulet).header(HttpHeaders.IF_MATCH, "\"0\""), collegue,
                "{\"quantiteLivree\": 2}").andExpect(status().isNoContent());

        // Act
        ResultActions reponse = envoyer(post(LOTS), tablette, lot(constat(UUID.randomUUID(), 0, "4.5")));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.resultats[0].statut").value("CONFLIT"))
                .andExpect(jsonPath("$.resultats[0].code").value("commun.conflit.modification-concurrente"))
                .andExpect(jsonPath("$.resultats[0].conflit.modifieLe", notNullValue()));
        assertThat(proprietaire().sql("SELECT count(*) FROM synchronisation.operation WHERE locataire_id = :t")
                .param("t", jeu.locataire()).query(Long.class).single()).isZero();
    }

    @Test
    void doitRejouerUnLotDansLOrdreAvecSesRefus() throws Exception {
        // Arrange
        String invalide = constat(UUID.randomUUID(), 1, "-1");
        String expiree = "{\"operationId\": \"" + UUID.randomUUID() + "\", \"type\": \"CONSTAT_RECEPTION\", \"saisieLe\": \""
                + Instant.now().minus(Duration.ofDays(4)) + "\", \"constat\": " + corpsConstat(0, "1") + "}";
        String autreTenant = "{\"operationId\": \"" + UUID.randomUUID() + "\", \"type\": \"COMPTE_INVENTAIRE\", \"saisieLe\": \""
                + Instant.now() + "\", \"compte\": {\"priseId\": \"" + UUID.randomUUID() + "\", \"denreeId\": \"" + jeu.cout.farine
                + "\", \"quantite\": 1, \"uniteId\": \"" + jeu.cout.kg + "\"}}";

        // Act
        ResultActions reponse = envoyer(post(LOTS), tablette, "{\"operations\": [" + constat(UUID.randomUUID(), 0, "3") + ", " + invalide
                + ", " + expiree + ", " + autreTenant + "]}");

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.resultats", hasSize(4)))
                .andExpect(jsonPath("$.resultats[0].statut").value("APPLIQUEE"))
                .andExpect(jsonPath("$.resultats[1].statut").value("REFUSEE"))
                .andExpect(jsonPath("$.resultats[1].code").value("approvisionnement.reception.quantite-invalide"))
                .andExpect(jsonPath("$.resultats[2].code").value("synchronisation.operation.expiree"))
                .andExpect(jsonPath("$.resultats[3].code").value("inventaire.prise.introuvable"));
    }

    @Test
    void doitAppliquerUnCompteEtRendreEnConflitLeCompteDUneAutrePersonne() throws Exception {
        // Arrange
        Instant lu = Instant.now().minusSeconds(60);
        envoyer(post(LOTS), tablette, lot(compte(UUID.randomUUID(), "12", lu))).andExpect(status().isOk())
                .andExpect(jsonPath("$.resultats[0].statut").value("APPLIQUEE"));
        String collegue = Jetons.porteur(jeu.locataire(), "synchronisation.synchroniser", "inventaire.lire", "inventaire.ecrire");

        // Act
        ResultActions reponse = envoyer(post(LOTS), collegue, lot(compte(UUID.randomUUID(), "15", lu)));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.resultats[0].statut").value("CONFLIT"))
                .andExpect(jsonPath("$.resultats[0].conflit.modifieLe", notNullValue()));
        assertThat(proprietaire().sql("SELECT quantite FROM inventaire.ligne_comptage WHERE locataire_id = :t AND prise_id = :p "
                + "AND denree_id = :d").param("t", jeu.locataire()).param("p", prise).param("d", jeu.cout.farine)
                .query(java.math.BigDecimal.class).single()).isEqualByComparingTo("12");
        envoyer(post(LOTS), tablette, lot(compte(UUID.randomUUID(), "13", lu))).andExpect(jsonPath("$.resultats[0].statut")
                .value("APPLIQUEE"));
    }

    @Test
    void doitRendreEnConflitUnConstatSurUneReceptionAttestee() throws Exception {
        // Arrange
        String receveur = Jetons.porteur(jeu.locataire(), "approvisionnement.lire", "approvisionnement.recevoir");
        envoyer(put(COMMANDES + "/" + commande + "/reception/lignes/" + jeu.cout.poulet).header(HttpHeaders.IF_MATCH, "\"0\""),
                receveur, "{\"quantiteLivree\": 1}").andExpect(status().isNoContent());
        envoyer(put(COMMANDES + "/" + commande + "/reception/lignes/" + jeu.cout.lait).header(HttpHeaders.IF_MATCH, "\"1\""),
                receveur, "{\"quantiteLivree\": 1}").andExpect(status().isNoContent());
        envoyer(post(COMMANDES + "/" + commande + "/reception/attestation").header(HttpHeaders.IF_MATCH, "\"2\""), receveur,
                "{\"atteste\": true}").andExpect(status().isNoContent());

        // Act
        ResultActions reponse = envoyer(post(LOTS), tablette, lot(constat(UUID.randomUUID(), 3, "4")));

        // Assert
        reponse.andExpect(jsonPath("$.resultats[0].statut").value("CONFLIT"))
                .andExpect(jsonPath("$.resultats[0].code").value("approvisionnement.reception.attestee"));
        envoyer(get(paquet(jeu.cout.site)), tablette).andExpect(jsonPath("$.receptions", hasSize(0)));
    }

    @Test
    void doitRefuserUnLotMalForme() throws Exception {
        // Act
        ResultActions vide = envoyer(post(LOTS), tablette, "{\"operations\": []}");

        // Assert
        vide.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].code").value("synchronisation.lot.vide"));
        envoyer(post(LOTS), tablette, "{\"operations\": [{\"operationId\": \"" + UUID.randomUUID() + "\", \"type\": \"INCONNU\", "
                + "\"saisieLe\": \"" + Instant.now() + "\"}]}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].champ").value("operations[0].type"));
    }

    private String commencee() throws Exception {
        String chef = Jetons.porteur(jeu.locataire(), "approvisionnement.lire", "approvisionnement.ecrire");
        String conseiller = Jetons.porteur(jeu.locataire(), "approvisionnement.lire", "approvisionnement.valider");
        String receveur = Jetons.porteur(jeu.locataire(), "approvisionnement.lire", "approvisionnement.recevoir");
        String demande = "{\"siteId\": \"" + jeu.cout.site + "\", \"fournisseurId\": \"" + jeu.cout.nord + "\", \"du\": \"" + jeu.debut
                + "\", \"au\": \"" + jeu.debut.plusDays(2) + "\", \"livraisonLe\": \"" + jeu.debut + "\"}";
        String id = JsonPath.read(envoyer(post(COMMANDES), chef, demande).andExpect(status().isCreated()).andReturn().getResponse()
                .getContentAsString(), "$.id");
        envoyer(post(COMMANDES + "/" + id + "/soumission").header(HttpHeaders.IF_MATCH, "\"0\""), chef).andExpect(status().isNoContent());
        envoyer(post(COMMANDES + "/" + id + "/validation").header(HttpHeaders.IF_MATCH, "\"1\""), conseiller)
                .andExpect(status().isNoContent());
        envoyer(post(COMMANDES + "/" + id + "/reception"), receveur, "{\"numeroBonLivraison\": \"BL-15\", \"livreeLe\": \""
                + LocalDate.now(Jetons.FUSEAU_TENANT) + "\"}").andExpect(status().isCreated());
        return id;
    }

    private UUID priseEnCours() {
        UUID id = UUID.randomUUID();
        proprietaire().sql("INSERT INTO inventaire.prise (locataire_id, id, site_id, periodicite_id, etat, commencee_par, commencee_le) "
                + "VALUES (:t, :id, :s, :p, 'EN_COURS', 'essai', now())").param("t", jeu.locataire()).param("id", id)
                .param("s", jeu.cout.site).param("p", UUID.randomUUID()).update();
        for (UUID denree : new UUID[]{jeu.cout.farine, jeu.cout.poulet}) {
            proprietaire().sql("INSERT INTO inventaire.ligne_comptage (locataire_id, prise_id, denree_id) VALUES (:t, :p, :d)")
                    .param("t", jeu.locataire()).param("p", id).param("d", denree).update();
        }
        return id;
    }

    private String constat(UUID cle, long version, String quantite) {
        return "{\"operationId\": \"" + cle + "\", \"type\": \"CONSTAT_RECEPTION\", \"saisieLe\": \"" + Instant.now()
                + "\", \"constat\": " + corpsConstat(version, quantite) + "}";
    }

    private String corpsConstat(long version, String quantite) {
        return "{\"commandeId\": \"" + commande + "\", \"denreeId\": \"" + jeu.cout.poulet + "\", \"versionLue\": " + version
                + ", \"quantiteLivree\": " + quantite + ", \"estConforme\": true}";
    }

    private String compte(UUID cle, String quantite, Instant lu) {
        return "{\"operationId\": \"" + cle + "\", \"type\": \"COMPTE_INVENTAIRE\", \"saisieLe\": \"" + Instant.now()
                + "\", \"compte\": {\"priseId\": \"" + prise + "\", \"denreeId\": \"" + jeu.cout.farine + "\", \"quantite\": " + quantite
                + ", \"uniteId\": \"" + jeu.cout.kg + "\", \"estConfirme\": true, \"luLe\": \"" + lu + "\"}}";
    }

    private static String lot(String operation) {
        return "{\"operations\": [" + operation + "]}";
    }

    private static String paquet(UUID site) {
        return "/api/v1/synchronisation/sites/" + site + "/paquet";
    }

    private ResultActions envoyer(MockHttpServletRequestBuilder requete, String jeton) throws Exception {
        return mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, jeton));
    }

    private ResultActions envoyer(MockHttpServletRequestBuilder requete, String jeton, String corps) throws Exception {
        return mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON).content(corps));
    }
}
