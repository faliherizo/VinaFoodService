package ca.vinaitsolution.vinafoodservice.approvisionnement.api;

import ca.vinaitsolution.vinafoodservice.approvisionnement.doublure.ApprovisionnementJeuEssai;
import ca.vinaitsolution.vinafoodservice.approvisionnement.doublure.PhotosEssai;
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
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Réception complète de bout en bout sur PostgreSQL réel (VF-91, EF-39, EF-41 ; ADR 0203) : livraison partielle et reliquat attendu,
 * réception suivante, solde avec motif, lieu de stockage porté au lot, substitution par une autre denrée, photos de non-conformité.
 */
class ReceptionCompleteControllerTest extends IntegrationPostgres {

    private static final String RACINE = "/api/v1/approvisionnement";
    private static final String COMMANDES = RACINE + "/commandes";
    private static final String SI_CORRESPOND = "If-Match";

    private ApprovisionnementJeuEssai jeu;
    private String chef;
    private String conseiller;
    private String receveur;
    private String lectrice;
    private UUID motif;
    private UUID chambre;

    @BeforeEach
    void preparerLeTenant() {
        jeu = new ApprovisionnementJeuEssai(proprietaire()).preparer();
        chef = Jetons.porteur(jeu.locataire(), "approvisionnement.lire", "approvisionnement.ecrire");
        conseiller = Jetons.porteur(jeu.locataire(), "approvisionnement.lire", "approvisionnement.valider");
        receveur = Jetons.porteur(jeu.locataire(), "approvisionnement.lire", "approvisionnement.recevoir");
        lectrice = Jetons.porteur(jeu.locataire(), "approvisionnement.lire");
        motif = motifDeRetour();
        chambre = lieu(jeu.cout.site, "CF-1", "Chambre froide");
        lieu(jeu.cout.autreSite, "AILLEURS-1", "Ailleurs");
    }

    @Test
    void doitAttendreLeReliquatPuisLeRecevoirParUneReceptionSuivante() throws Exception {
        // Arrange
        String commande = partielle();

        // Act
        ResultActions suivante = commencer(commande, "BL-2");

        // Assert
        suivante.andExpect(status().isCreated()).andExpect(header().string(HttpHeaders.ETAG, "\"0\""));
        String lait = "$.articles[?(@.denreeId == '" + jeu.cout.lait + "')]";
        envoyer(get(reception(commande)), lectrice).andExpect(status().isOk())
                .andExpect(jsonPath("$.rang").value(2)).andExpect(jsonPath("$.numeroBonLivraison").value("BL-2"))
                .andExpect(jsonPath("$.reliquat").value("AUCUN"))
                .andExpect(jsonPath("$.livraisonsPrecedentes", hasSize(1)))
                .andExpect(jsonPath("$.livraisonsPrecedentes[0].rang").value(1))
                .andExpect(jsonPath("$.livraisonsPrecedentes[0].numeroBonLivraison").value("BL-1"))
                .andExpect(jsonPath("$.livraisonsPrecedentes[0].attestee.par").isNotEmpty())
                .andExpect(jsonPath("$.articles", hasSize(1)))
                .andExpect(jsonPath(lait + ".commandee").value(0.25))
                .andExpect(jsonPath(lait + ".commandeeInitiale").value(1.0));
        constater(commande, jeu.cout.lait, "\"0\"", "{\"quantiteLivree\": 0.25}").andExpect(status().isNoContent());
        attester(commande, "\"1\"", "{\"atteste\": true}").andExpect(status().isNoContent());
        envoyer(get(RACINE + "/receptions"), lectrice).andExpect(jsonPath("$.elements[0].etatReception").value("ATTESTEE"));
        BigDecimal entreLait = proprietaire().sql("SELECT sum(quantite) FROM inventaire.mouvement WHERE locataire_id = :t "
                + "AND denree_id = :d AND nature = 'ENTREE'").param("t", jeu.locataire()).param("d", jeu.cout.lait).query(BigDecimal.class)
                .single();
        assertThat(entreLait).isEqualByComparingTo("16");
    }

    @Test
    void doitMontrerLeReliquatAttenduDansLaListeEtLaLecture() throws Exception {
        // Arrange
        String commande = partielle();

        // Act
        ResultActions liste = envoyer(get(RACINE + "/receptions"), lectrice);

        // Assert
        liste.andExpect(status().isOk()).andExpect(jsonPath("$.elements[0].etatReception").value("RELIQUAT_ATTENDU"));
        String lait = "$.articles[?(@.denreeId == '" + jeu.cout.lait + "')]";
        envoyer(get(reception(commande)), lectrice).andExpect(jsonPath("$.rang").value(1))
                .andExpect(jsonPath("$.reliquat").value("ATTENDU"))
                .andExpect(jsonPath(lait + ".restante").value(0.25));
        envoyer(get(RACINE + "/sites/" + jeu.cout.site + "/besoins").param("du", jour(0)).param("au", jour(2)), lectrice)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.besoins[?(@.denreeId == '" + jeu.cout.lait + "')].enAttente").value(4.0))
                .andExpect(jsonPath("$.besoins[?(@.denreeId == '" + jeu.cout.poulet + "')].enAttente").value(0.0));
    }

    @Test
    void doitSolderLeReliquatAvecUnMotif() throws Exception {
        // Arrange
        String commande = partielle();

        // Act
        ResultActions reponse = solder(commande, "\"3\"", "{\"motif\": \"Produit discontinué\"}");

        // Assert
        reponse.andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"4\""));
        envoyer(get(reception(commande)), lectrice).andExpect(jsonPath("$.reliquat").value("SOLDE"))
                .andExpect(jsonPath("$.soldeReliquat.motif").value("Produit discontinué"))
                .andExpect(jsonPath("$.soldeReliquat.par").isNotEmpty())
                .andExpect(jsonPath("$.etat").value("ATTESTEE"));
        envoyer(get(RACINE + "/receptions"), lectrice).andExpect(jsonPath("$.elements[0].etatReception").value("RELIQUAT_SOLDE"));
        commencer(commande, "BL-2").andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("approvisionnement.reception.deja-commencee"));
        envoyer(get(RACINE + "/sites/" + jeu.cout.site + "/besoins").param("du", jour(0)).param("au", jour(2)), lectrice)
                .andExpect(jsonPath("$.besoins[?(@.denreeId == '" + jeu.cout.lait + "')].enAttente").value(0.0));
    }

    @Test
    void doitRefuserUnSoldeSansMotif() throws Exception {
        // Arrange
        String partielle = partielle();

        // Act
        ResultActions reponse = solder(partielle, "\"3\"", "{\"motif\": \" \"}");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("motif"))
                .andExpect(jsonPath("$.erreurs[0].code").value("approvisionnement.reception.motif-solde-invalide"));
    }

    @Test
    void doitRefuserUnSoldeSurUneVersionPerimee() throws Exception {
        // Arrange
        String partielle = partielle();

        // Act
        ResultActions reponse = solder(partielle, "\"2\"", "{\"motif\": \"Rupture\"}");

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("commun.conflit.modification-concurrente"));
    }

    @Test
    void doitRefuserUnSoldeSansReliquatAttendu() throws Exception {
        // Arrange
        String enCours = commencee();

        // Act
        ResultActions reponse = solder(enCours, "\"0\"", "{\"motif\": \"Rupture\"}");

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("approvisionnement.reception.aucun-reliquat"));
    }

    @Test
    void doitExigerLaVersionLuePourSolder() throws Exception {
        // Arrange
        MockHttpServletRequestBuilder sansVersion = post(reception(partielle()) + "/reliquat/solde");

        // Act
        ResultActions reponse = envoyer(sansVersion, receveur, "{\"motif\": \"Rupture\"}");

        // Assert
        reponse.andExpect(status().is(428));
    }

    @Test
    void doitReserverLeSoldeAuReceveur() throws Exception {
        // Arrange
        MockHttpServletRequestBuilder parLaLectrice = post(reception(partielle()) + "/reliquat/solde").header(SI_CORRESPOND, "\"3\"");

        // Act
        ResultActions reponse = envoyer(parLaLectrice, lectrice, "{\"motif\": \"Rupture\"}");

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitRefuserDAttendreUnReliquatQuandToutEstLivre() throws Exception {
        // Arrange
        String commande = commencee();
        constater(commande, jeu.cout.poulet, "\"0\"", "{\"quantiteLivree\": 1}").andExpect(status().isNoContent());
        constater(commande, jeu.cout.lait, "\"1\"", "{\"quantiteLivree\": 1}").andExpect(status().isNoContent());

        // Act
        ResultActions reponse = attester(commande, "\"2\"", "{\"atteste\": true, \"reliquatAttendu\": true}");

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("approvisionnement.reception.sans-reliquat"));
    }

    @Test
    void doitListerLesLieuxDuSiteDeLaCommande() throws Exception {
        // Arrange
        String commande = commencee();

        // Act
        ResultActions reponse = envoyer(get(reception(commande) + "/lieux"), receveur);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.lieux", hasSize(1)))
                .andExpect(jsonPath("$.lieux[0].id").value(chambre.toString())).andExpect(jsonPath("$.lieux[0].code").value("CF-1"));
    }

    @Test
    void doitRangerLeLotAuLieuChoisiAuConstat() throws Exception {
        // Arrange
        String commande = commencee();
        constater(commande, jeu.cout.poulet, "\"0\"", "{\"quantiteLivree\": 1, \"numeroLot\": \"L-77\", \"lieuStockageId\": \""
                + chambre + "\"}").andExpect(status().isNoContent());
        constater(commande, jeu.cout.lait, "\"1\"", "{\"quantiteLivree\": 1}").andExpect(status().isNoContent());

        // Act
        ResultActions reponse = attester(commande, "\"2\"", "{\"atteste\": true}");

        // Assert
        reponse.andExpect(status().isNoContent());
        envoyer(get(reception(commande)), lectrice).andExpect(jsonPath("$.articles[?(@.denreeId == '" + jeu.cout.poulet
                + "')].constat.lieuStockageId").value(chambre.toString()));
        assertThat(proprietaire().sql("SELECT lieu_id FROM inventaire.lot WHERE locataire_id = :t AND numero = 'L-77'")
                .param("t", jeu.locataire()).query(UUID.class).list()).containsExactly(chambre);
    }

    @Test
    void doitRefuserUnLieuDUnAutreSite() throws Exception {
        // Arrange
        String commande = commencee();
        UUID ailleurs = proprietaire().sql("SELECT id FROM organisation.lieu_stockage WHERE locataire_id = :t AND code = 'AILLEURS-1'")
                .param("t", jeu.locataire()).query(UUID.class).single();

        // Act
        ResultActions reponse = constater(commande, jeu.cout.poulet, "\"0\"", "{\"quantiteLivree\": 1, \"numeroLot\": \"L-1\", "
                + "\"lieuStockageId\": \"" + ailleurs + "\"}");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("lieuStockageId"))
                .andExpect(jsonPath("$.erreurs[0].code").value("approvisionnement.reception.lieu-inconnu"));
    }

    @Test
    void doitRefuserUnLieuSansLotNiPeremption() throws Exception {
        // Arrange
        String commande = commencee();

        // Act
        ResultActions reponse = constater(commande, jeu.cout.poulet, "\"0\"", "{\"quantiteLivree\": 1, \"lieuStockageId\": \""
                + chambre + "\"}");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("lieuStockageId"))
                .andExpect(jsonPath("$.erreurs[0].code").value("approvisionnement.reception.lieu-sans-lot"));
    }

    @Test
    void doitReserverLesLieuxAuReceveur() throws Exception {
        // Arrange
        String commande = commencee();

        // Act
        ResultActions reponse = envoyer(get(reception(commande) + "/lieux"), lectrice);

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitProposerLesSubstitutsDuCatalogueDuFournisseur() throws Exception {
        // Arrange
        String commande = commencee();
        Offre cuisse = offreNord("Haut de cuisse de poulet", "60.00");

        // Act
        ResultActions reponse = envoyer(get(reception(commande) + "/substituts").param("recherche", "cuisse"), receveur);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.substituts", hasSize(1)))
                .andExpect(jsonPath("$.substituts[0].articleId").value(cuisse.article().toString()))
                .andExpect(jsonPath("$.substituts[0].prix").value(60.0));
    }

    @Test
    void doitFaireEntrerUnSubstitutDUneAutreDenreeSousSaPropreIdentite() throws Exception {
        // Arrange
        String commande = commencee();
        Offre cuisse = offreNord("Haut de cuisse de poulet", "60.00");
        constater(commande, jeu.cout.poulet, "\"0\"", "{\"quantiteLivree\": 1}").andExpect(status().isNoContent());
        constater(commande, jeu.cout.lait, "\"1\"", "{\"quantiteLivree\": 1, \"substitution\": {\"estAcceptee\": true, \"denreeId\": \""
                + cuisse.denree() + "\", \"articleId\": \"" + cuisse.article() + "\"}}").andExpect(status().isNoContent());

        // Act
        ResultActions reponse = attester(commande, "\"2\"", "{\"atteste\": true}");

        // Assert
        reponse.andExpect(status().isNoContent());
        String substitution = "$.articles[?(@.denreeId == '" + jeu.cout.lait + "')].constat.substitution";
        envoyer(get(reception(commande)), lectrice)
                .andExpect(jsonPath(substitution + ".description").value("Haut de cuisse de poulet — Caisse de 10"))
                .andExpect(jsonPath(substitution + ".produit.denreeId").value(cuisse.denree().toString()))
                .andExpect(jsonPath(substitution + ".produit.prixConvenu").value(60.0))
                .andExpect(jsonPath(substitution + ".ecart.ecartPrix").value(38.6))
                .andExpect(jsonPath(substitution + ".ecart.facteurSubstitut").value(10.0));
        List<Map<String, Object>> entrees = proprietaire().sql("SELECT denree_id, quantite FROM inventaire.mouvement "
                + "WHERE locataire_id = :t AND nature = 'ENTREE'").param("t", jeu.locataire()).query().listOfRows();
        assertThat(entrees).extracting(entree -> entree.get("denree_id") + " " + ((BigDecimal) entree.get("quantite"))
                .stripTrailingZeros().toPlainString()).containsExactlyInAnyOrder(jeu.cout.poulet + " 18", cuisse.denree() + " 10");
    }

    @Test
    void doitRefuserUnSubstitutSansArticle() throws Exception {
        // Arrange
        String commande = commencee();

        // Act
        ResultActions reponse = constater(commande, jeu.cout.lait, "\"0\"", substitution(jeu.cout.poulet, null));

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("substitution.articleId"))
                .andExpect(jsonPath("$.erreurs[0].code").value("approvisionnement.reception.substitut-incomplet"));
    }

    @Test
    void doitRefuserUnSubstitutHorsDesOffresDuFournisseur() throws Exception {
        // Arrange
        String commande = commencee();

        // Act
        ResultActions reponse = constater(commande, jeu.cout.lait, "\"0\"", substitution(jeu.cout.poulet, jeu.cout.pouletSud));

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].code").value("approvisionnement.reception.substitut-inconnu"));
    }

    @Test
    void doitRefuserUnSubstitutDUneDenreeDejaAttendue() throws Exception {
        // Arrange
        String commande = commencee();

        // Act
        ResultActions reponse = constater(commande, jeu.cout.lait, "\"0\"", substitution(jeu.cout.poulet, jeu.cout.pouletNord));

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("approvisionnement.reception.substitut-deja-attendu"));
    }

    @Test
    void doitNeRienProposerPourUneRechercheTropCourte() throws Exception {
        // Arrange
        String commande = commencee();

        // Act
        ResultActions reponse = envoyer(get(reception(commande) + "/substituts").param("recherche", "p"), receveur);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.substituts", hasSize(0)));
    }

    @Test
    void doitJoindreUnePhotoNettoyeeAUnArticleNonConformeEtLaRelire() throws Exception {
        // Arrange
        String commande = commencee();
        constater(commande, jeu.cout.poulet, "\"0\"", nonConforme()).andExpect(status().isNoContent());
        byte[] jpeg = PhotosEssai.jpeg(PhotosEssai.segment(0xE1, "Exif " + PhotosEssai.SECRET),
                PhotosEssai.segment(0xDB, new byte[] {0, 1, 2}));

        // Act
        ResultActions reponse = photographier(commande, jeu.cout.poulet, MediaType.IMAGE_JPEG, jpeg);

        // Assert
        String photo = JsonPath.read(reponse.andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.LOCATION, startsWith(reception(commande) + "/photos/")))
                .andReturn().getResponse().getContentAsString(), "$.id");
        envoyer(get(reception(commande)), lectrice).andExpect(jsonPath("$.articles[?(@.denreeId == '" + jeu.cout.poulet
                + "')].photos[0].id").value(photo)).andExpect(jsonPath("$.articles[?(@.denreeId == '" + jeu.cout.poulet
                + "')].photos[0].typeMedia").value("image/jpeg"));
        envoyer(get(reception(commande) + "/photos/" + photo + "/contenu"), lectrice).andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_JPEG))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, "inline"))
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, matchesPattern(".*private.*")))
                .andExpect(content().bytes(PhotosEssai.jpeg()));
        assertThat(proprietaire().sql("SELECT empreinte FROM approvisionnement.photo_constat WHERE locataire_id = :t")
                .param("t", jeu.locataire()).query(String.class).single()).hasSize(64);
    }

    @Test
    void doitNeRienProposerSansRecherche() throws Exception {
        // Arrange
        String commande = commencee();

        // Act
        ResultActions reponse = envoyer(get(reception(commande) + "/substituts"), receveur);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.substituts", hasSize(0)));
    }

    @Test
    void doitNeRienProposerPourUneRechercheTropLongue() throws Exception {
        // Arrange
        String commande = commencee();
        String recherche = "p".repeat(151);

        // Act
        ResultActions reponse = envoyer(get(reception(commande) + "/substituts").param("recherche", recherche), receveur);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.substituts", hasSize(0)));
    }

    @Test
    void doitRefuserUnePhotoDUnFormatNonAdmis() throws Exception {
        // Arrange
        String commande = nonConformeEtLaitRecu();

        // Act
        ResultActions reponse = photographier(commande, jeu.cout.poulet, MediaType.IMAGE_PNG, "GIF89a".getBytes());

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].code").value("approvisionnement.reception.photo-format-invalide"));
    }

    @Test
    void doitRefuserUnePhotoTropGrosse() throws Exception {
        // Arrange
        String commande = nonConformeEtLaitRecu();

        // Act
        ResultActions reponse = photographier(commande, jeu.cout.poulet, MediaType.IMAGE_PNG, new byte[6 * 1024 * 1024]);

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].code").value("approvisionnement.reception.photo-taille-invalide"));
    }

    @Test
    void doitRefuserUnTypeDeMediaAutreQueJpegOuPng() throws Exception {
        // Arrange
        String commande = nonConformeEtLaitRecu();

        // Act
        ResultActions reponse = photographier(commande, jeu.cout.poulet, MediaType.IMAGE_GIF, PhotosEssai.png());

        // Assert
        reponse.andExpect(status().isUnsupportedMediaType());
    }

    @Test
    void doitRefuserUnePhotoDUnArticleConforme() throws Exception {
        // Arrange
        String commande = nonConformeEtLaitRecu();

        // Act
        ResultActions reponse = photographier(commande, jeu.cout.lait, MediaType.IMAGE_PNG, PhotosEssai.png());

        // Assert
        reponse.andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("approvisionnement.reception.photo-sans-non-conformite"));
    }

    @Test
    void doitRefuserUneQuatriemePhoto() throws Exception {
        // Arrange
        String commande = nonConformeEtLaitRecu();
        photographier(commande, jeu.cout.poulet, MediaType.IMAGE_PNG, PhotosEssai.png()).andExpect(status().isCreated());
        photographier(commande, jeu.cout.poulet, MediaType.IMAGE_PNG, PhotosEssai.png()).andExpect(status().isCreated());
        photographier(commande, jeu.cout.poulet, MediaType.IMAGE_PNG, PhotosEssai.png()).andExpect(status().isCreated());

        // Act
        ResultActions reponse = photographier(commande, jeu.cout.poulet, MediaType.IMAGE_PNG, PhotosEssai.png());

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("approvisionnement.reception.plafond-photos"));
        assertThat(proprietaire().sql("SELECT count(*) FROM approvisionnement.photo_constat WHERE locataire_id = :t")
                .param("t", jeu.locataire()).query(Long.class).single()).isEqualTo(3L);
    }

    @Test
    void doitReserverLeDepotDesPhotosAuReceveur() throws Exception {
        // Arrange
        String commande = nonConformeEtLaitRecu();
        MockHttpServletRequestBuilder depot = post(reception(commande) + "/lignes/" + jeu.cout.poulet + "/photos")
                .contentType(MediaType.IMAGE_PNG).content(PhotosEssai.png());

        // Act
        ResultActions reponse = envoyer(depot, lectrice);

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitTaireLesLieuxHorsDeLaPorteeDuSite() throws Exception {
        // Arrange
        String commande = commencee();
        String ailleurs = Jetons.porteurLimite(jeu.locataire(), jeu.cout.autreSite, "approvisionnement.lire",
                "approvisionnement.recevoir");

        // Act
        ResultActions reponse = envoyer(get(reception(commande) + "/lieux"), ailleurs);

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void doitTaireLesSubstitutsHorsDeLaPorteeDuSite() throws Exception {
        // Arrange
        String commande = commencee();
        String ailleurs = Jetons.porteurLimite(jeu.locataire(), jeu.cout.autreSite, "approvisionnement.lire",
                "approvisionnement.recevoir");

        // Act
        ResultActions reponse = envoyer(get(reception(commande) + "/substituts").param("recherche", "poitrine"), ailleurs);

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void doitTaireLaPhotoHorsDeLaPorteeDuSite() throws Exception {
        // Arrange
        String commande = commencee();
        String photo = photographiee(commande);
        String ailleurs = Jetons.porteurLimite(jeu.locataire(), jeu.cout.autreSite, "approvisionnement.lire",
                "approvisionnement.recevoir");

        // Act
        ResultActions reponse = envoyer(get(reception(commande) + "/photos/" + photo + "/contenu"), ailleurs);

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void doitRefuserLeDepotDUnePhotoHorsDeLaPorteeDuSite() throws Exception {
        // Arrange
        String commande = commencee();
        String ailleurs = Jetons.porteurLimite(jeu.locataire(), jeu.cout.autreSite, "approvisionnement.lire",
                "approvisionnement.recevoir");

        // Act
        ResultActions reponse = envoyer(post(reception(commande) + "/lignes/" + jeu.cout.poulet + "/photos")
                .contentType(MediaType.IMAGE_PNG).content(PhotosEssai.png()), ailleurs);

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void doitTaireLaPhotoDUneAutreCommande() throws Exception {
        // Arrange
        String autre = commencee(3);
        String commande = commencee();
        String photo = photographiee(commande);

        // Act
        ResultActions reponse = envoyer(get(reception(autre) + "/photos/" + photo + "/contenu"), lectrice);

        // Assert
        reponse.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("approvisionnement.reception.photo-introuvable"));
    }

    @Test
    void doitTaireUnePhotoInconnue() throws Exception {
        // Arrange
        String commande = commencee();
        photographiee(commande);

        // Act
        ResultActions reponse = envoyer(get(reception(commande) + "/photos/" + UUID.randomUUID() + "/contenu"), lectrice);

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void doitTaireUnePhotoAUnAutreTenant() throws Exception {
        // Arrange
        String commande = commencee();
        String photo = photographiee(commande);
        String etranger = Jetons.porteur(UUID.randomUUID(), "approvisionnement.lire");

        // Act
        ResultActions reponse = envoyer(get(reception(commande) + "/photos/" + photo + "/contenu"), etranger);

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void doitMontrerLaPhotoAuFournisseurDeLaCommande() throws Exception {
        // Arrange
        String commande = commencee();
        String photo = photographiee(commande);
        String nord = Jetons.porteurRattache(jeu.locataire(), jeu.cout.nord, "approvisionnement.lire", "tarification.lire");

        // Act
        ResultActions reponse = envoyer(get(reception(commande) + "/photos/" + photo + "/contenu"), nord);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(content().contentType(MediaType.IMAGE_PNG));
    }

    @Test
    void doitTaireLaPhotoAUnAutreFournisseur() throws Exception {
        // Arrange
        // le jeton rattaché à un fournisseur n'a qu'un rattachement à la fois (même sujet pour les mêmes permissions).
        String commande = commencee();
        String photo = photographiee(commande);
        String sud = Jetons.porteurRattache(jeu.locataire(), jeu.cout.sud, "approvisionnement.lire", "tarification.lire");

        // Act
        ResultActions reponse = envoyer(get(reception(commande) + "/photos/" + photo + "/contenu"), sud);

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void doitRefuserUnePhotoApresLAttestation() throws Exception {
        // Arrange
        String commande = commencee();
        constater(commande, jeu.cout.poulet, "\"0\"", nonConforme()).andExpect(status().isNoContent());
        constater(commande, jeu.cout.lait, "\"1\"", "{\"quantiteLivree\": 1}").andExpect(status().isNoContent());
        attester(commande, "\"2\"", "{\"atteste\": true}").andExpect(status().isNoContent());

        // Act
        ResultActions reponse = photographier(commande, jeu.cout.poulet, MediaType.IMAGE_PNG, PhotosEssai.png());

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("approvisionnement.reception.attestee"));
    }

    /** Commande reçue en partie : poulet entier, lait 0,75 caisse ; attestée avec le reliquat attendu (version 3). */
    private String partielle() throws Exception {
        String commande = commencee();
        constater(commande, jeu.cout.poulet, "\"0\"", "{\"quantiteLivree\": 1}").andExpect(status().isNoContent());
        constater(commande, jeu.cout.lait, "\"1\"", "{\"quantiteLivree\": 0.75}").andExpect(status().isNoContent());
        attester(commande, "\"2\"", "{\"atteste\": true, \"reliquatAttendu\": true}").andExpect(status().isNoContent());
        return commande;
    }

    /** Denrée et article du fournisseur Nord. */
    private record Offre(UUID denree, UUID article) {
    }

    /** Une denrée hors de la commande (kg), son article chez Nord en caisse de 10 et son prix en vigueur depuis le 2026-11-02. */
    private Offre offreNord(String nom, String prix) {
        Offre offre = new Offre(UUID.randomUUID(), UUID.randomUUID());
        UUID liste = UUID.randomUUID();
        proprietaire().sql("INSERT INTO catalogue.denree (locataire_id, id, code, nom, categorie_id, unite_principale_id, modifie_par) "
                + "VALUES (:t, :id, 'PRO-9', :nom, :t, :u, 'essai')").param("t", jeu.locataire()).param("id", offre.denree())
                .param("nom", nom).param("u", jeu.cout.kg).update();
        proprietaire().sql("INSERT INTO catalogue.article_fournisseur (locataire_id, id, denree_id, fournisseur_id, code_produit, format, "
                + "unite_commande_id, facteur, est_actif) VALUES (:t, :id, :d, :f, 'N-90', 'Caisse de 10', :t, 10, TRUE)")
                .param("t", jeu.locataire()).param("id", offre.article()).param("d", offre.denree()).param("f", jeu.cout.nord).update();
        proprietaire().sql("INSERT INTO tarification.liste_prix (locataire_id, id, fournisseur_id, en_vigueur_le, source, etat, "
                + "nombre_lignes, en_quarantaine, en_erreur, charge_par, charge_le, version, modifie_par, modifie_le) VALUES (:t, :id, :f, "
                + "DATE '2026-11-02', 'FICHIER', 'APPLIQUEE', 1, 0, 0, 'essai', now(), 0, 'essai', now())")
                .param("t", jeu.locataire()).param("id", liste).param("f", jeu.cout.nord).update();
        proprietaire().sql("INSERT INTO tarification.ligne_liste_prix (locataire_id, liste_id, numero, code_produit, prix_saisi, "
                + "article_id, denree_id, designation, format, prix, statut) VALUES (:t, :l, 1, 'N-90', :prix, :a, :d, :nom, "
                + "'Caisse de 10', CAST(:prix AS numeric), 'APPLIQUEE')").param("t", jeu.locataire()).param("l", liste).param("prix", prix)
                .param("a", offre.article()).param("d", offre.denree()).param("nom", nom).update();
        proprietaire().sql("INSERT INTO tarification.prix (locataire_id, id, article_id, fournisseur_id, denree_id, montant, "
                + "en_vigueur_le, source, liste_id, numero_ligne, cree_par, cree_le) VALUES (:t, gen_random_uuid(), :a, :f, :d, "
                + "CAST(:prix AS numeric), DATE '2026-11-02', 'FICHIER', :l, 1, 'essai', now())").param("t", jeu.locataire())
                .param("a", offre.article()).param("f", jeu.cout.nord).param("d", offre.denree()).param("prix", prix).param("l", liste)
                .update();
        return offre;
    }

    /** Poulet constaté non conforme, lait reçu : la réception est en version 2. */
    private String nonConformeEtLaitRecu() throws Exception {
        String commande = commencee();
        constater(commande, jeu.cout.poulet, "\"0\"", nonConforme()).andExpect(status().isNoContent());
        constater(commande, jeu.cout.lait, "\"1\"", "{\"quantiteLivree\": 1}").andExpect(status().isNoContent());
        return commande;
    }

    /** Une photo du poulet constaté non conforme ; rend son identifiant. */
    private String photographiee(String commande) throws Exception {
        constater(commande, jeu.cout.poulet, "\"0\"", nonConforme()).andExpect(status().isNoContent());
        return JsonPath.read(photographier(commande, jeu.cout.poulet, MediaType.IMAGE_PNG, PhotosEssai.png())
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");
    }

    /** Constat du lait remplacé par la denrée donnée, acceptée, avec ou sans article. */
    private static String substitution(UUID denree, UUID article) {
        return "{\"quantiteLivree\": 1, \"substitution\": {\"estAcceptee\": true, \"denreeId\": \"" + denree + "\""
                + (article == null ? "" : ", \"articleId\": \"" + article + "\"") + "}}";
    }

    private String nonConforme() {
        return "{\"quantiteLivree\": 1, \"estConforme\": false, \"motifRetourId\": \"" + motif + "\", \"quantiteRetournee\": 1}";
    }

    private UUID motifDeRetour() {
        UUID catalogue = UUID.randomUUID();
        UUID valeur = UUID.randomUUID();
        proprietaire().sql("INSERT INTO referentiel.catalogue (locataire_id, id, code, libelles) VALUES (:t, :c, 'MOTIFS_RETOUR', "
                + "CAST('{\"fr-CA\": \"Motifs de retour\"}' AS jsonb))").param("t", jeu.locataire()).param("c", catalogue).update();
        proprietaire().sql("INSERT INTO referentiel.valeur_catalogue (locataire_id, id, catalogue_id, code, libelles, ordre, effet_du) "
                        + "VALUES (:t, :id, :c, 'MAUVAISE_QUALITE', CAST('{\"fr-CA\": \"Mauvaise qualité\"}' AS jsonb), 1, "
                        + "DATE '2000-01-01')")
                .param("t", jeu.locataire()).param("id", valeur).param("c", catalogue).update();
        proprietaire().sql("INSERT INTO referentiel.designation_catalogue (locataire_id, role, catalogue_id) "
                + "VALUES (:t, 'approvisionnement.motifs-retour', :c)").param("t", jeu.locataire()).param("c", catalogue).update();
        return valeur;
    }

    private UUID lieu(UUID site, String code, String nom) {
        UUID id = UUID.randomUUID();
        proprietaire().sql("INSERT INTO organisation.lieu_stockage (locataire_id, id, installation_id, code, nom) VALUES (:t, :id, :s, "
                + ":code, :nom)").param("t", jeu.locataire()).param("id", id).param("s", site).param("code", code).param("nom", nom)
                .update();
        return id;
    }

    private String commencee() throws Exception {
        return commencee(0);
    }

    /** Commande des trois jours qui suivent le décalage, soumise, validée et commencée ; deux décalages disjoints, deux commandes. */
    private String commencee(int decalage) throws Exception {
        String demande = "{\"siteId\": \"" + jeu.cout.site + "\", \"fournisseurId\": \"" + jeu.cout.nord + "\", \"du\": \""
                + jour(decalage) + "\", \"au\": \"" + jour(decalage + 2) + "\", \"livraisonLe\": \"" + jour(decalage) + "\"}";
        String commande = JsonPath.read(envoyer(post(COMMANDES), chef, demande).andExpect(status().isCreated()).andReturn().getResponse()
                .getContentAsString(), "$.id");
        envoyer(post(COMMANDES + "/" + commande + "/soumission").header(SI_CORRESPOND, "\"0\""), chef).andExpect(status().isNoContent());
        envoyer(post(COMMANDES + "/" + commande + "/validation").header(SI_CORRESPOND, "\"1\""), conseiller)
                .andExpect(status().isNoContent());
        commencer(commande, "BL-1").andExpect(status().isCreated());
        return commande;
    }

    private ResultActions commencer(String commande, String numero) throws Exception {
        return envoyer(post(reception(commande)), receveur, "{\"numeroBonLivraison\": \"" + numero + "\", \"livreeLe\": \""
                + LocalDate.now(Jetons.FUSEAU_TENANT) + "\"}");
    }

    private ResultActions constater(String commande, UUID denree, String version, String corps) throws Exception {
        return envoyer(put(reception(commande) + "/lignes/" + denree).header(SI_CORRESPOND, version), receveur, corps);
    }

    private ResultActions attester(String commande, String version, String corps) throws Exception {
        return envoyer(post(reception(commande) + "/attestation").header(SI_CORRESPOND, version), receveur, corps);
    }

    private ResultActions solder(String commande, String version, String corps) throws Exception {
        return envoyer(post(reception(commande) + "/reliquat/solde").header(SI_CORRESPOND, version), receveur, corps);
    }

    private ResultActions photographier(String commande, UUID denree, MediaType type, byte[] octets) throws Exception {
        return mvc.perform(post(reception(commande) + "/lignes/" + denree + "/photos").header(HttpHeaders.AUTHORIZATION, receveur)
                .contentType(type).content(octets));
    }

    private static String reception(String commande) {
        return COMMANDES + "/" + commande + "/reception";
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
