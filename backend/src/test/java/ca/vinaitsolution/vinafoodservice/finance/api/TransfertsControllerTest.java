package ca.vinaitsolution.vinafoodservice.finance.api;

import ca.vinaitsolution.vinafoodservice.cout.doublure.CoutJeuEssai;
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
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Transferts intersites de bout en bout sur PostgreSQL réel (VF-23, EF-54) : envoi, approbation par une autre personne, sortie et
 * entrée de nature TRANSFERT au coût moyen pondéré de l'émetteur, charge interne du bénéficiaire, production centralisée au coût de
 * revient, portée d'organisation et versions ; lots choisis à l'envoi, reçus au site bénéficiaire, annulation en transit (VF-58).
 */
class TransfertsControllerTest extends IntegrationPostgres {

    private static final String FINANCE = "/api/v1/finance";
    private static final String TRANSFERTS = FINANCE + "/transferts";
    private static final String CATALOGUES = "/api/v1/referentiels/catalogues";

    private CoutJeuEssai jeu;
    private String chef;
    private String conseiller;
    private String gerant;
    private String lecteur;
    private String typeDenrees;

    @BeforeEach
    void preparer() throws Exception {
        jeu = new CoutJeuEssai(proprietaire()).preparer();
        chef = Jetons.porteur(jeu.locataire, "finance.lire", "finance.transferer", "finance.approuver", "finance.parametrer",
                "referentiel.lire", "referentiel.administrer");
        conseiller = Jetons.porteur(jeu.locataire, "finance.lire", "finance.approuver");
        gerant = Jetons.porteur(jeu.locataire, "finance.lire", "finance.transferer");
        lecteur = Jetons.porteur(jeu.locataire, "finance.lire");
        typeDenrees = valeurDesignee("finance.types-charge-interne", "TRANSFERT_DENREES");
        proprietaire().sql("""
                INSERT INTO inventaire.mouvement (locataire_id, id, site_id, denree_id, nature, quantite, unite_id, cout_unitaire, valeur,
                                                  auteur, survenu_le)
                VALUES (:t, :id, :site, :farine, 'ENTREE', 25.000, :kg, 1.800000, 45.0000, 'essai', now() - interval '1 day')
                """).param("t", jeu.locataire).param("id", UUID.randomUUID()).param("site", jeu.site).param("farine", jeu.farine)
                .param("kg", jeu.kg).update();
    }

    @Test
    void doitRendreLesReferencesAvecLesSitesLisiblesEtEmetteurs() throws Exception {
        // Act
        ResultActions reponse = envoyer(get(FINANCE + "/references"), lecteur);

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$.typesCharge[0].id").value(typeDenrees))
                .andExpect(jsonPath("$.typesCharge[0].enVigueur").value(true))
                .andExpect(jsonPath("$.sites[?(@.id == '" + jeu.site + "')].lisible").value(contains(true)))
                .andExpect(jsonPath("$.sites[?(@.id == '" + jeu.site + "')].emetteur").value(contains(false)))
                .andExpect(jsonPath("$.seuilApprobation").value(nullValue()))
                .andExpect(jsonPath("$.cataloguesManquants").value(hasItem("catalogue.unites")));
    }

    @Test
    void doitApprouverPuisRecevoirUnTransfertAuDelaDuSeuilEtImputerLaCharge() throws Exception {
        // Arrange
        envoyer(put(FINANCE + "/parametres").header(HttpHeaders.IF_MATCH, "\"0\""), chef, "{\"seuilApprobation\": 5}")
                .andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"1\""));
        String transfert = idCree(envoyer(post(TRANSFERTS), chef, envoi("DENREES", typeDenrees, jeu.farine, "5")));
        envoyer(post(TRANSFERTS + "/" + transfert + "/approbation").header(HttpHeaders.IF_MATCH, "\"0\""), chef)
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("finance.transfert.approbation-par-l-auteur"));
        envoyer(post(TRANSFERTS + "/" + transfert + "/approbation").header(HttpHeaders.IF_MATCH, "\"0\""), conseiller)
                .andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"1\""));

        // Act
        ResultActions reception = envoyer(post(TRANSFERTS + "/" + transfert + "/reception").header(HttpHeaders.IF_MATCH, "\"1\""), gerant,
                "{\"lignes\": [{\"quantiteRecue\": 4}], \"motif\": \"Sac percé\"}");

        // Assert
        reception.andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"2\""));
        envoyer(get(TRANSFERTS + "/" + transfert), lecteur).andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ETAG, "\"2\""))
                .andExpect(jsonPath("$.transfert.etat").value("RECU"))
                .andExpect(jsonPath("$.transfert.numero").value("T-" + java.time.Year.now().getValue() + "-0001"))
                .andExpect(jsonPath("$.transfert.valeur").value(9.0))
                .andExpect(jsonPath("$.transfert.chargeInterne").value(7.2))
                .andExpect(jsonPath("$.chargeInterne.montant").value(7.2))
                .andExpect(jsonPath("$.chargeInterne.typeChargeId").value(typeDenrees))
                .andExpect(jsonPath("$.lignes[0].quantiteRecue").value(4.0))
                .andExpect(jsonPath("$.lignes[0].coutUnitaire").value(1.8))
                .andExpect(jsonPath("$.lignes[0].uniteId").value(jeu.kg.toString()))
                .andExpect(jsonPath("$.actes.decision.par").value(Jetons.sujet("finance.lire", "finance.approuver")))
                .andExpect(jsonPath("$.actes.motifEcart").value("Sac percé"));
        assertThat(mouvements(transfert)).containsExactly(
                Map.of("site_id", jeu.site, "quantite", new BigDecimal("-5.000"), "cout_unitaire", new BigDecimal("1.800000")),
                Map.of("site_id", jeu.autreSite, "quantite", new BigDecimal("4.000"), "cout_unitaire", new BigDecimal("1.800000")));
        envoyer(post(TRANSFERTS + "/" + transfert + "/reception").header(HttpHeaders.IF_MATCH, "\"2\""), gerant,
                "{\"lignes\": [{\"quantiteRecue\": 4}], \"motif\": \"Encore\"}").andExpect(status().isConflict());
        envoyer(get(TRANSFERTS).param("siteId", jeu.autreSite.toString()).param("sens", "RECUS"), lecteur).andExpect(status().isOk())
                .andExpect(jsonPath("$.elements[0].id").value(transfert))
                .andExpect(jsonPath("$.elements[0].chargeInterne").value(7.2));
    }

    @Test
    void doitRefuserUnTransfertSansToucherAuStock() throws Exception {
        // Arrange
        envoyer(put(FINANCE + "/parametres").header(HttpHeaders.IF_MATCH, "\"0\""), chef, "{\"seuilApprobation\": 1}")
                .andExpect(status().isNoContent());
        String transfert = idCree(envoyer(post(TRANSFERTS), chef, envoi("DENREES", typeDenrees, jeu.farine, "2")));

        // Act
        ResultActions refus = envoyer(post(TRANSFERTS + "/" + transfert + "/refus").header(HttpHeaders.IF_MATCH, "\"0\""), conseiller,
                "{\"motif\": \"Budget atteint\"}");

        // Assert
        refus.andExpect(status().isNoContent());
        envoyer(get(TRANSFERTS).param("siteId", jeu.site.toString()).param("sens", "A_APPROUVER"), lecteur).andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(0));
        envoyer(get(TRANSFERTS + "/" + transfert), lecteur).andExpect(jsonPath("$.transfert.etat").value("REFUSE"))
                .andExpect(jsonPath("$.actes.motifRefus").value("Budget atteint"))
                .andExpect(jsonPath("$.chargeInterne").value(nullValue()));
        assertThat(mouvements(transfert)).isEmpty();
        envoyer(get(FINANCE + "/parametres"), lecteur).andExpect(status().isOk()).andExpect(header().string(HttpHeaders.ETAG, "\"1\""))
                .andExpect(jsonPath("$.seuilApprobation").value(1.0));
    }

    @Test
    void doitExpedierDirectementSousLeSeuilEtListerSelonLeSens() throws Exception {
        // Arrange
        String transfert = idCree(envoyer(post(TRANSFERTS), gerant, envoi("DENREES", typeDenrees, jeu.farine, "2.5")));

        // Act
        ResultActions recus = envoyer(get(TRANSFERTS).param("siteId", jeu.autreSite.toString()).param("sens", "RECUS"), lecteur);

        // Assert
        recus.andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elements[0].id").value(transfert))
                .andExpect(jsonPath("$.elements[0].etat").value("EN_TRANSIT"))
                .andExpect(jsonPath("$.elements[0].valeur").value(4.5))
                .andExpect(jsonPath("$.elements[0].contenu.premierObjet").value("Farine tout usage"))
                .andExpect(jsonPath("$.elements[0].contenu.nombreLignes").value(1));
        envoyer(get(TRANSFERTS).param("siteId", jeu.site.toString()), lecteur).andExpect(jsonPath("$.elements[0].id").value(transfert));
        assertThat(mouvements(transfert)).hasSize(1);
    }

    @Test
    void doitValoriserLaProductionCentraliseeAuCoutDeRevientEtRefuserUnCoutPartiel() throws Exception {
        // Arrange
        String typeProduction = valeur("finance.types-charge-interne", "PRODUCTION_CENTRALISEE");

        // Act
        ResultActions envoi = envoyer(post(TRANSFERTS), gerant, envoi("PRODUCTION_CENTRALISEE", typeProduction, jeu.saute, "10"));

        // Assert
        String transfert = idCree(envoi);
        envoyer(get(TRANSFERTS + "/" + transfert), lecteur).andExpect(jsonPath("$.transfert.nature").value("PRODUCTION_CENTRALISEE"))
                .andExpect(jsonPath("$.lignes[0].objetNom").value("Sauté"))
                .andExpect(jsonPath("$.lignes[0].uniteId").value(nullValue()));
        assertThat(mouvements(transfert)).isEmpty();
        envoyer(post(TRANSFERTS), gerant, envoi("PRODUCTION_CENTRALISEE", typeProduction, jeu.pouletCreme, "10"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].champ").value("lignes[0].objetId"))
                .andExpect(jsonPath("$.erreurs[0].code").value("finance.transfert.cout-indisponible"));
    }

    @Test
    void doitRefuserUnEnvoiAuDelaDuStockEtNommerLesChampsInvalides() throws Exception {
        // Act
        ResultActions excedent = envoyer(post(TRANSFERTS), gerant, envoi("DENREES", typeDenrees, jeu.farine, "26"));

        // Assert
        excedent.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].code").value("finance.transfert.stock-insuffisant"));
        envoyer(post(TRANSFERTS), gerant, "{\"nature\": \"DENREES\", \"siteEmetteurId\": \"" + jeu.site + "\", \"siteBeneficiaireId\": \""
                + jeu.site + "\", \"typeChargeId\": \"" + typeDenrees + "\", \"lignes\": [{\"objetId\": \"" + jeu.farine + "\"}]}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[*].champ").value(contains("siteBeneficiaireId", "lignes[0].quantite")));
        envoyer(post(TRANSFERTS), gerant, "{\"nature\": \"DENREES\", \"siteEmetteurId\": \"" + jeu.site + "\", \"lignes\": [null]}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[*].champ").value(hasItem("lignes")));
    }

    @Test
    void doitRefuserLEnvoiSansPermissionEtTaireLesTransfertsEtSitesInconnus() throws Exception {
        // Act
        ResultActions sansPermission = envoyer(post(TRANSFERTS), lecteur, envoi("DENREES", typeDenrees, jeu.farine, "1"));

        // Assert
        sansPermission.andExpect(status().isForbidden());
        envoyer(get(TRANSFERTS + "/" + UUID.randomUUID()), lecteur).andExpect(status().isNotFound());
        envoyer(get(TRANSFERTS).param("siteId", UUID.randomUUID().toString()), lecteur).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("finance.site.introuvable"));
        envoyer(post(TRANSFERTS + "/" + UUID.randomUUID() + "/approbation").header(HttpHeaders.IF_MATCH, "\"0\""), conseiller)
                .andExpect(status().isNotFound());
        envoyer(put(FINANCE + "/parametres").header(HttpHeaders.IF_MATCH, "\"0\""), gerant, "{\"seuilApprobation\": 5}")
                .andExpect(status().isForbidden());
    }

    @Test
    void doitTaireUnTransfertDUnAutreTenant() throws Exception {
        // Arrange
        String transfert = idCree(envoyer(post(TRANSFERTS), gerant, envoi("DENREES", typeDenrees, jeu.farine, "1")));
        String etranger = Jetons.porteur(UUID.randomUUID(), "finance.lire");

        // Act
        ResultActions reponse = envoyer(get(TRANSFERTS + "/" + transfert), etranger);

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void doitChercherLesDenreesEtListerLesMets() throws Exception {
        // Act
        ResultActions denrees = envoyer(get(FINANCE + "/denrees").param("texte", "farine"), lecteur);

        // Assert
        denrees.andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(jeu.farine.toString()))
                .andExpect(jsonPath("$[0].uniteId").value(jeu.kg.toString()));
        envoyer(get(FINANCE + "/mets").param("taille", "50"), lecteur).andExpect(status().isOk())
                .andExpect(jsonPath("$.elements[*].nom").value(hasItem("Sauté")));
        envoyer(get(FINANCE + "/denrees").param("texte", "f"), lecteur).andExpect(status().isBadRequest());
    }

    @Test
    void doitEnvoyerUnLotChoisiPuisAnnulerLeTransfertEnTransitEtRendreLeLotALEmetteur() throws Exception {
        // Arrange
        UUID lot = lot("F-1042", "10");
        envoyer(get(FINANCE + "/lots-transferables").param("siteId", jeu.site.toString()).param("denreeId", jeu.farine.toString()), gerant)
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].lotId").value(lot.toString()))
                .andExpect(jsonPath("$[0].numero").value("F-1042")).andExpect(jsonPath("$[0].quantite").value(10.0));
        String transfert = idCree(envoyer(post(TRANSFERTS), gerant, envoiAvecLot(lot, "4")));
        envoyer(get(TRANSFERTS + "/" + transfert), lecteur).andExpect(jsonPath("$.lignes[0].lots[0].lotId").value(lot.toString()))
                .andExpect(jsonPath("$.lignes[0].lots[0].numero").value("F-1042"))
                .andExpect(jsonPath("$.lignes[0].lots[0].peremption").value("2027-01-15"));
        envoyer(post(TRANSFERTS + "/" + transfert + "/annulation"), gerant, "{\"motif\": \"Camion en panne\"}")
                .andExpect(status().isPreconditionRequired());
        envoyer(post(TRANSFERTS + "/" + transfert + "/annulation").header(HttpHeaders.IF_MATCH, "\"0\""), gerant, "{}")
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("motif"));
        envoyer(post(TRANSFERTS + "/" + transfert + "/annulation").header(HttpHeaders.IF_MATCH, "\"0\""), lecteur,
                "{\"motif\": \"Camion en panne\"}").andExpect(status().isForbidden());
        envoyer(post(TRANSFERTS + "/" + transfert + "/annulation").header(HttpHeaders.IF_MATCH, "\"0\""),
                Jetons.porteur(UUID.randomUUID(), "finance.lire", "finance.transferer"), "{\"motif\": \"Camion en panne\"}")
                .andExpect(status().isNotFound());

        // Act
        ResultActions annulation = envoyer(post(TRANSFERTS + "/" + transfert + "/annulation").header(HttpHeaders.IF_MATCH, "\"0\""),
                gerant, "{\"motif\": \"Camion en panne\"}");

        // Assert
        annulation.andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"1\""));
        envoyer(get(TRANSFERTS + "/" + transfert), lecteur).andExpect(jsonPath("$.transfert.etat").value("ANNULE"))
                .andExpect(jsonPath("$.actes.motifAnnulation").value("Camion en panne"))
                .andExpect(jsonPath("$.actes.annulation.par").value(Jetons.sujet("finance.lire", "finance.transferer")))
                .andExpect(jsonPath("$.chargeInterne").value(nullValue()));
        assertThat(restantDuLot(lot)).isEqualByComparingTo("10");
        assertThat(stock(jeu.site)).isEqualByComparingTo("25");
        envoyer(post(TRANSFERTS + "/" + transfert + "/annulation").header(HttpHeaders.IF_MATCH, "\"1\""), gerant,
                "{\"motif\": \"Encore\"}").andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("finance.transfert.transition-invalide"));
    }

    @Test
    void doitRecevoirLesLotsAuSiteBeneficiaireAvecLeurNumeroEtLeurPeremption() throws Exception {
        // Arrange
        UUID lot = lot("F-2001", "6");
        String transfert = idCree(envoyer(post(TRANSFERTS), gerant, envoiAvecLot(lot, "5")));

        // Act
        ResultActions reception = envoyer(post(TRANSFERTS + "/" + transfert + "/reception").header(HttpHeaders.IF_MATCH, "\"0\""), gerant,
                "{\"lignes\": [{\"quantiteRecue\": 5}]}");

        // Assert
        reception.andExpect(status().isNoContent());
        envoyer(get(FINANCE + "/lots-transferables").param("siteId", jeu.autreSite.toString()).param("denreeId", jeu.farine.toString()),
                gerant).andExpect(status().isOk()).andExpect(jsonPath("$[0].numero").value("F-2001"))
                .andExpect(jsonPath("$[0].peremption").value("2027-01-15")).andExpect(jsonPath("$[0].quantite").value(5.0));
        assertThat(restantDuLot(lot)).isEqualByComparingTo("1");
        envoyer(get(FINANCE + "/lots-transferables").param("siteId", jeu.site.toString()), gerant).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].champ").value("denreeId"));
        envoyer(get(FINANCE + "/lots-transferables").param("siteId", UUID.randomUUID().toString()).param("denreeId", jeu.farine.toString()),
                gerant).andExpect(status().isNotFound());
        envoyer(get(FINANCE + "/lots-transferables").param("siteId", jeu.site.toString()).param("denreeId", jeu.farine.toString()),
                lecteur).andExpect(status().isForbidden());
        envoyer(post(TRANSFERTS), gerant, envoiAvecLot(lot, "2")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].champ").value("lignes[0].lots[0].quantite"))
                .andExpect(jsonPath("$.erreurs[0].code").value("finance.transfert.lot-insuffisant"));
    }

    /** Lot de farine en stock au site émetteur, créé de la quantité donnée. */
    private UUID lot(String numero, String quantite) {
        UUID lot = UUID.randomUUID();
        proprietaire().sql("""
                INSERT INTO inventaire.lot (locataire_id, id, site_id, denree_id, unite_id, numero, peremption, cree_par, cree_le)
                VALUES (:t, :id, :site, :farine, :kg, :numero, DATE '2027-01-15', 'essai', now() - interval '1 day')
                """).param("t", jeu.locataire).param("id", lot).param("site", jeu.site).param("farine", jeu.farine).param("kg", jeu.kg)
                .param("numero", numero).update();
        proprietaire().sql("""
                INSERT INTO inventaire.imputation_lot (locataire_id, lot_id, quantite, raison, auteur, survenu_le)
                VALUES (:t, :lot, :quantite::numeric, 'CREATION', 'essai', now() - interval '1 day')
                """).param("t", jeu.locataire).param("lot", lot).param("quantite", quantite).update();
        return lot;
    }

    private BigDecimal restantDuLot(UUID lot) {
        return proprietaire().sql("SELECT sum(quantite) FROM inventaire.imputation_lot WHERE locataire_id = :t AND lot_id = :lot")
                .param("t", jeu.locataire).param("lot", lot).query(BigDecimal.class).single();
    }

    private BigDecimal stock(UUID site) {
        return proprietaire().sql("SELECT sum(quantite) FROM inventaire.mouvement WHERE locataire_id = :t AND site_id = :site "
                + "AND denree_id = :farine").param("t", jeu.locataire).param("site", site).param("farine", jeu.farine)
                .query(BigDecimal.class).single();
    }

    private String envoiAvecLot(UUID lot, String quantite) {
        return "{\"nature\": \"DENREES\", \"siteEmetteurId\": \"" + jeu.site + "\", \"siteBeneficiaireId\": \"" + jeu.autreSite
                + "\", \"typeChargeId\": \"" + typeDenrees + "\", \"lignes\": [{\"objetId\": \"" + jeu.farine + "\", \"quantite\": 5, "
                + "\"lots\": [{\"lotId\": \"" + lot + "\", \"quantite\": " + quantite + "}]}]}";
    }

    private List<Map<String, Object>> mouvements(String transfert) {
        return proprietaire().sql("SELECT site_id, quantite, cout_unitaire FROM inventaire.mouvement WHERE locataire_id = :t "
                        + "AND origine_type = 'TRANSFERT' AND origine_id = :o AND nature = 'TRANSFERT' ORDER BY quantite")
                .param("t", jeu.locataire).param("o", UUID.fromString(transfert)).query().listOfRows();
    }

    private String envoi(String nature, String type, UUID objet, String quantite) {
        return "{\"nature\": \"" + nature + "\", \"siteEmetteurId\": \"" + jeu.site + "\", \"siteBeneficiaireId\": \"" + jeu.autreSite
                + "\", \"typeChargeId\": \"" + type + "\", \"lignes\": [{\"objetId\": \"" + objet + "\", \"quantite\": " + quantite + "}]}";
    }

    private String valeurDesignee(String role, String code) throws Exception {
        String catalogue = idCree(envoyer(post(CATALOGUES), chef, "{\"code\": \"" + role.replace('.', '-')
                + "\", \"libelles\": {\"fr-CA\": \"Catalogue\"}}"));
        String valeur = idCree(envoyer(post(CATALOGUES + "/" + catalogue + "/valeurs"), chef, "{\"code\": \"" + code
                + "\", \"libelles\": {\"fr-CA\": \"" + code + "\"}, \"effetDu\": \"2026-01-01\"}"));
        envoyer(post("/api/v1/referentiels/designations"), chef, "{\"role\": \"" + role + "\", \"catalogueId\": \"" + catalogue + "\"}")
                .andExpect(status().isNoContent());
        return valeur;
    }

    private String valeur(String role, String code) throws Exception {
        String catalogue = proprietaire().sql("SELECT catalogue_id FROM referentiel.designation_catalogue WHERE locataire_id = :t AND role = :r")
                .param("t", jeu.locataire).param("r", role).query(String.class).single();
        return idCree(envoyer(post(CATALOGUES + "/" + catalogue + "/valeurs"), chef, "{\"code\": \"" + code
                + "\", \"libelles\": {\"fr-CA\": \"" + code + "\"}, \"effetDu\": \"2026-01-01\"}"));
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
