package ca.vinaitsolution.vinafoodservice.finance.api;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.doublure.CoutJeuEssai;
import ca.vinaitsolution.vinafoodservice.finance.domaine.evenement.ReponseFournisseurDonnee;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.evenement.ImputationFinanceEcouteur;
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
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.nullValue;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Contrôle des prix facturés de bout en bout sur PostgreSQL réel (VF-21, EF-43) : prix convenu au contrat lu par le port publié de la
 * tarification, réception attestée lue par celui de l'approvisionnement, saisie d'une facture, écart et ses facteurs, cycle de vie
 * d'une demande de crédit avec double contrôle, portée d'organisation, versions et refus par défaut ; contrepassation d'un refus ou
 * de l'écart d'une acceptation partielle au journal, idempotente, et devise de tenue proposée à la saisie (VF-97, ADR 0209).
 */
class ControlePrixControllerTest extends IntegrationPostgres {

    private static final String FINANCE = "/api/v1/finance";
    private static final String CONTROLE = FINANCE + "/controle-prix";
    private static final String DEMANDES = FINANCE + "/demandes";
    private static final String SEMAINE = "2026-W49";
    private static final String COMMANDE = "C-2026-0101";
    private static final String EN_ATTENTE = "C-2026-0102";
    private static final byte[] PDF = "%PDF-1.7\n1 0 obj << /Type /Catalog >> endobj\n%%EOF".getBytes(StandardCharsets.ISO_8859_1);

    @Autowired
    private ImputationFinanceEcouteur imputations;

    private CoutJeuEssai jeu;
    private String acheteur;
    private String verificatrice;
    private String lecteur;
    private String ailleurs;

    @BeforeEach
    void preparer() {
        jeu = new CoutJeuEssai(proprietaire()).preparer();
        acheteur = Jetons.porteur(jeu.locataire, "finance.controle.lire", "finance.controle.saisir", "finance.controle.emettre",
                "finance.parametrer");
        verificatrice = Jetons.porteur(jeu.locataire, "finance.controle.lire", "finance.controle.saisir", "finance.controle.emettre");
        lecteur = Jetons.porteur(jeu.locataire, "finance.controle.lire");
        ailleurs = Jetons.porteurLimite(jeu.locataire, jeu.autreSite, "finance.controle.lire");
        proprietaire().sql("""
                INSERT INTO tarification.prix_convenu (locataire_id, contrat_id, article_id, rang, denree_id, code_produit, designation,
                                                       format, prix, tolerance)
                SELECT c.locataire_id, c.id, :article, 1, :denree, 'N-44120', 'Poitrine de poulet', 'Caisse de 18', 88.0000, 2.00
                FROM tarification.contrat c WHERE c.locataire_id = :t AND c.numero = 'CA-NORD'
                """).param("t", jeu.locataire).param("article", jeu.pouletNord).param("denree", jeu.poulet).update();
        UUID commande = commande(COMMANDE, jeu.poulet, jeu.pouletNord);
        commande(EN_ATTENTE, jeu.lait, jeu.laitNord);
        UUID reception = UUID.randomUUID();
        proprietaire().sql("""
                INSERT INTO approvisionnement.reception (locataire_id, id, commande_id, bon_livraison, livree_le, etat, version,
                                                         commencee_par, commencee_le, modifie_par, modifie_le)
                VALUES (:t, :id, :c, 'BL-1', DATE '2026-11-30', 'EN_COURS', 0, 'essai', now(), 'essai', now())
                """).param("t", jeu.locataire).param("id", reception).param("c", commande).update();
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

    private UUID commande(String numero, UUID denree, UUID article) {
        UUID id = UUID.randomUUID();
        proprietaire().sql("""
                INSERT INTO approvisionnement.commande (locataire_id, id, numero, site_id, fournisseur_id, periode_du, periode_au,
                                                        livraison_le, etat, version, prepare_par, prepare_le, modifie_par, modifie_le,
                                                        envoyee_le)
                VALUES (:t, :id, :numero, :site, :f, DATE '2026-11-30', DATE '2026-12-06', DATE '2026-11-30', 'ENVOYEE', 2, 'essai', now(),
                        'essai', now(), now())
                """).param("t", jeu.locataire).param("id", id).param("numero", numero).param("site", jeu.site).param("f", jeu.nord)
                .update();
        proprietaire().sql("""
                INSERT INTO approvisionnement.ligne_commande (locataire_id, commande_id, denree_id, denree_nom, unite_id, article_id,
                                                              code_produit, format, facteur, besoin_menus, stock, en_attente, proposee,
                                                              commandee, prix)
                VALUES (:t, :c, :d, 'Poitrine de poulet', :kg, :a, 'N-44120', 'Caisse de 18', 18, 50, 0, 0, 3, 3, 88)
                """).param("t", jeu.locataire).param("c", id).param("d", denree).param("kg", jeu.kg).param("a", article).update();
        return id;
    }

    private String facture(String numero, String commande, UUID denree, String prix) {
        return """
                {"numero": "%s", "dateFacture": "2026-11-30", "commandeNumero": "%s",
                 "lignes": [{"denreeId": "%s", "quantiteFacturee": 3, "prixFacture": %s}]}
                """.formatted(numero, commande, denree, prix);
    }

    private String demandeEnEcart() throws Exception {
        String facture = idCree(envoyer(post(FINANCE + "/factures"), acheteur, facture("F-77812", COMMANDE, jeu.poulet, "92")));
        return idCree(envoyer(post(DEMANDES), acheteur, """
                {"factureId": "%s", "denreeIds": ["%s"], "motif": "Prix facturé au-dessus du prix convenu"}
                """.formatted(facture, jeu.poulet)));
    }

    @Test
    void doitControlerLaSemaineAvecLePrixConvenuEtLaQuantiteRecue() throws Exception {
        // Arrange
        envoyer(post(FINANCE + "/factures"), acheteur, facture("F-77812", COMMANDE, jeu.poulet, "92"))
                .andExpect(status().isCreated()).andExpect(header().string(HttpHeaders.LOCATION, startsWith(FINANCE + "/factures/")));
        envoyer(post(FINANCE + "/factures"), acheteur, facture("F-77813", EN_ATTENTE, jeu.lait, "21.40")).andExpect(status().isCreated());

        // Act
        ResultActions controle = envoyer(get(CONTROLE).param("semaine", SEMAINE), lecteur);

        // Assert
        controle.andExpect(status().isOk())
                .andExpect(jsonPath("$.semaine").value(SEMAINE))
                .andExpect(jsonPath("$.du").value("2026-11-30"))
                .andExpect(jsonPath("$.indicateurs.facturesControlees").value(1))
                .andExpect(jsonPath("$.indicateurs.lignesEnEcart").value(1))
                .andExpect(jsonPath("$.indicateurs.montantEnEcart").value(12.0))
                .andExpect(jsonPath("$.lignes.total").value(2))
                .andExpect(jsonPath("$.lignes.elements[0].factureNumero").value("F-77812"))
                .andExpect(jsonPath("$.lignes.elements[0].fournisseurNom").value("Distribution Nord"))
                .andExpect(jsonPath("$.lignes.elements[0].siteNom").value("CAMP"))
                .andExpect(jsonPath("$.lignes.elements[0].receptionAttestee").value(true))
                .andExpect(jsonPath("$.lignes.elements[0].livreeLe").value("2026-11-30"))
                .andExpect(jsonPath("$.lignes.elements[0].quantiteRecue").value(3.0))
                .andExpect(jsonPath("$.lignes.elements[0].prixConvenu").value(88.0))
                .andExpect(jsonPath("$.lignes.elements[0].sourcePrix").value("CONTRAT"))
                .andExpect(jsonPath("$.lignes.elements[0].tolerancePourcentage").value(2.0))
                .andExpect(jsonPath("$.lignes.elements[0].ecartPrix").value(12.0))
                .andExpect(jsonPath("$.lignes.elements[0].statut").value("EN_ECART"))
                .andExpect(jsonPath("$.lignes.elements[0].suite").value("CREDIT"))
                .andExpect(jsonPath("$.lignes.elements[0].demande").value(nullValue()))
                .andExpect(jsonPath("$.lignes.elements[1].statut").value("SUSPENDU"))
                .andExpect(jsonPath("$.lignes.elements[1].prixConvenu").value(nullValue()));
        envoyer(get(CONTROLE).param("semaine", SEMAINE), ailleurs).andExpect(status().isOk())
                .andExpect(jsonPath("$.lignes.total").value(0));
    }

    @Test
    void doitPreparerEmettrePuisReglerUneDemandeDeCreditAvecDoubleControle() throws Exception {
        // Arrange
        envoyer(put(CONTROLE + "/parametres").header(HttpHeaders.IF_MATCH, "\"0\""), acheteur,
                "{\"tolerancePourcentage\": 1, \"toleranceMontant\": 5, \"seuilDoubleControle\": 10}")
                .andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"1\""));
        String demande = demandeEnEcart();
        envoyer(post(DEMANDES + "/" + demande + "/emission").header(HttpHeaders.IF_MATCH, "\"0\""), acheteur)
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("finance.demande.emission-par-l-auteur"));
        envoyer(post(DEMANDES + "/" + demande + "/emission").header(HttpHeaders.IF_MATCH, "\"0\""), verificatrice)
                .andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"1\""));
        envoyer(post(DEMANDES + "/" + demande + "/reponse").header(HttpHeaders.IF_MATCH, "\"1\""), acheteur, "{\"acceptee\": false}")
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("motif"));
        envoyer(post(DEMANDES + "/" + demande + "/reponse").header(HttpHeaders.IF_MATCH, "\"1\""), acheteur, "{\"acceptee\": true}")
                .andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"2\""));

        // Act
        ResultActions reglement = envoyer(post(DEMANDES + "/" + demande + "/reglement").header(HttpHeaders.IF_MATCH, "\"2\""), acheteur);

        // Assert
        reglement.andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"3\""));
        envoyer(get(DEMANDES + "/" + demande), lecteur).andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ETAG, "\"3\""))
                .andExpect(jsonPath("$.demande.numero").value(matchesPattern("CR-\\d{4}-0001")))
                .andExpect(jsonPath("$.demande.nature").value("CREDIT"))
                .andExpect(jsonPath("$.demande.etat").value("REGLEE"))
                .andExpect(jsonPath("$.demande.factureNumero").value("F-77812"))
                .andExpect(jsonPath("$.demande.montant").value(12.0))
                .andExpect(jsonPath("$.demande.devise").value("CAD"))
                .andExpect(jsonPath("$.motif").value("Prix facturé au-dessus du prix convenu"))
                .andExpect(jsonPath("$.lignes[0].facteurs.prixConvenu").value(88.0))
                .andExpect(jsonPath("$.lignes[0].facteurs.sourcePrix").value("CONTRAT"))
                .andExpect(jsonPath("$.actes.preparation.par").value(Jetons.sujet("finance.controle.lire", "finance.controle.saisir",
                        "finance.controle.emettre", "finance.parametrer")))
                .andExpect(jsonPath("$.actes.emission.par").value(Jetons.sujet("finance.controle.lire", "finance.controle.saisir",
                        "finance.controle.emettre")))
                .andExpect(jsonPath("$.actes.reponse.acceptee").value(true))
                .andExpect(jsonPath("$.actes.reglement.le").exists());
        envoyer(get(DEMANDES).param("etat", "REGLEE"), lecteur).andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elements[0].id").value(demande));
        envoyer(get(CONTROLE).param("semaine", SEMAINE).param("ecartsSeulement", "true"), lecteur)
                .andExpect(jsonPath("$.lignes.elements[0].demande.etat").value("REGLEE"));
        envoyer(get(DEMANDES + "/" + demande), ailleurs).andExpect(status().isNotFound());
    }

    @Test
    void doitPresenterLaCommandeAFacturerEtNommerUneCommandeIntrouvable() throws Exception {
        // Act
        ResultActions commande = envoyer(get(CONTROLE + "/commandes/" + COMMANDE), acheteur);

        // Assert
        commande.andExpect(status().isOk())
                .andExpect(jsonPath("$.numero").value(COMMANDE))
                .andExpect(jsonPath("$.fournisseurNom").value("Distribution Nord"))
                .andExpect(jsonPath("$.siteNom").value("CAMP"))
                .andExpect(jsonPath("$.receptionAttestee").value(true))
                .andExpect(jsonPath("$.articles[0].codeProduit").value("N-44120"))
                .andExpect(jsonPath("$.articles[0].quantiteRecue").value(3.0))
                .andExpect(jsonPath("$.articles[0].prixCommande").value(88.0));
        envoyer(get(CONTROLE + "/commandes/C-2099-9999"), acheteur).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("finance.commande.introuvable"));
    }

    @Test
    void doitRendreLesReferencesEtLesParametresParDefaut() throws Exception {
        // Arrange
        envoyer(post(FINANCE + "/factures"), acheteur, facture("F-77812", COMMANDE, jeu.poulet, "92")).andExpect(status().isCreated());

        // Act
        ResultActions references = envoyer(get(CONTROLE + "/references"), lecteur);

        // Assert
        references.andExpect(status().isOk())
                .andExpect(jsonPath("$.perimetre").value("TENANT"))
                .andExpect(jsonPath("$.semaineCourante").value(matchesPattern("\\d{4}-W\\d{2}")))
                .andExpect(jsonPath("$.parametres.devise").value("CAD"))
                .andExpect(jsonPath("$.fournisseurs[0].id").value(jeu.nord.toString()))
                .andExpect(jsonPath("$.fournisseurs[0].nom").value("Distribution Nord"))
                .andExpect(jsonPath("$.parametres.seuilDoubleControle").value(nullValue()))
                .andExpect(jsonPath("$.sites.length()").value(3));
        envoyer(get(CONTROLE + "/parametres"), lecteur).andExpect(status().isOk()).andExpect(header().string(HttpHeaders.ETAG, "\"0\""))
                .andExpect(jsonPath("$.tolerancePourcentage").value(0.0));
    }

    @Test
    void doitNommerLesErreursDeSaisieEtRefuserUnNumeroDejaSaisi() throws Exception {
        // Arrange
        envoyer(post(FINANCE + "/factures"), acheteur, facture("F-1", COMMANDE, jeu.poulet, "92")).andExpect(status().isCreated());

        // Act
        ResultActions invalide = envoyer(post(FINANCE + "/factures"), acheteur, facture("F-2", COMMANDE, jeu.poulet, "0"));

        // Assert
        invalide.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("lignes[0].prixFacture"));
        envoyer(post(FINANCE + "/factures"), acheteur, facture("F-1", COMMANDE, jeu.poulet, "92")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("finance.facture.numero-deja-saisi"));
        envoyer(post(FINANCE + "/factures"), acheteur, "{\"numero\": \"F-3\", \"dateFacture\": \"2026-11-30\", \"commandeNumero\": \""
                + COMMANDE + "\", \"lignes\": [null]}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].champ").value("lignes"));
    }

    @Test
    void doitRefuserUneDemandeSurUneLigneDejaDemandeeOuSansEcart() throws Exception {
        // Arrange
        demandeEnEcart();
        String facture = idCree(envoyer(post(FINANCE + "/factures"), acheteur, facture("F-88", COMMANDE, jeu.poulet, "88")));

        // Act
        ResultActions sansEcart = envoyer(post(DEMANDES), acheteur, "{\"factureId\": \"%s\", \"denreeIds\": [\"%s\", null], \"motif\": \"x\"}"
                .formatted(facture, jeu.poulet));

        // Assert
        sansEcart.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].code").value("finance.demande.lignes-invalides"));
        envoyer(post(DEMANDES), acheteur, "{\"factureId\": \"%s\", \"denreeIds\": [], \"motif\": \"x\"}".formatted(UUID.randomUUID()))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("finance.facture.introuvable"));
    }

    @Test
    void doitExigerLaVersionLueEtRefuserParDefaut() throws Exception {
        // Arrange
        String demande = demandeEnEcart();

        // Act
        ResultActions sansVersion = envoyer(post(DEMANDES + "/" + demande + "/emission"), verificatrice);

        // Assert
        sansVersion.andExpect(status().isPreconditionRequired());
        envoyer(post(DEMANDES + "/" + demande + "/reglement").header(HttpHeaders.IF_MATCH, "\"0\""), acheteur)
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("finance.demande.transition-invalide"));
        envoyer(post(DEMANDES + "/" + demande + "/emission").header(HttpHeaders.IF_MATCH, "\"0\""), lecteur).andExpect(status().isForbidden());
        envoyer(put(CONTROLE + "/parametres").header(HttpHeaders.IF_MATCH, "\"0\""), verificatrice, "{}").andExpect(status().isForbidden());
        envoyer(get(CONTROLE).param("semaine", "2026-49"), lecteur).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].champ").value("semaine"));
        envoyer(get(DEMANDES).param("etat", "OUVERTE"), lecteur).andExpect(status().isBadRequest());
        envoyer(get(DEMANDES + "/" + UUID.randomUUID()), lecteur).andExpect(status().isNotFound());
    }

    @Test
    void doitExporterLeControleFiltreEnCsvDansLaLangueDemandee() throws Exception {
        // Arrange
        envoyer(post(FINANCE + "/factures"), acheteur, facture("F-77812", COMMANDE, jeu.poulet, "92")).andExpect(status().isCreated());
        envoyer(post(FINANCE + "/factures"), acheteur, facture("F-77813", EN_ATTENTE, jeu.lait, "21.40")).andExpect(status().isCreated());

        // Act
        ResultActions export = envoyer(get(CONTROLE + "/export.csv").param("semaine", SEMAINE).param("ecartsSeulement", "true"), lecteur);

        // Assert
        String csv = export.andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, startsWith("text/csv")))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, containsString("controle-prix-2026-W49.csv")))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(csv).contains("Semaine;2026-W49", "Lignes en écart;1", "Facture", "Prix de référence", "F-77812", "Contrat", "En écart",
                "Demande de crédit", "F-77813;", "Suspendu");
        String anglais = envoyer(get(CONTROLE + "/export.csv").param("semaine", SEMAINE).header(HttpHeaders.ACCEPT_LANGUAGE, "en-CA"),
                lecteur).andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(anglais).contains("Reference price", "F-77812", "F-77813", "On hold");
        String horsPortee = envoyer(get(CONTROLE + "/export.csv").param("semaine", SEMAINE), ailleurs).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(horsPortee).doesNotContain("F-77812");
        envoyer(get(CONTROLE + "/export.csv"), lecteur).andExpect(status().isBadRequest());
        envoyer(get(CONTROLE + "/export.csv").param("semaine", SEMAINE), Jetons.porteur(jeu.locataire, "finance.lire"))
                .andExpect(status().isForbidden());
    }

    @Test
    void doitJoindreListerEtTelechargerLesPiecesDUneDemande() throws Exception {
        // Arrange
        String demande = demandeEnEcart();
        String pieces = DEMANDES + "/" + demande + "/pieces-jointes";

        // Act
        ResultActions ajout = envoyer(post(pieces).param("nom", "C:\\BL\\bon de livraison.pdf").contentType("application/pdf").content(PDF),
                acheteur);

        // Assert
        String adresse = ajout.andExpect(status().isCreated()).andExpect(header().string(HttpHeaders.LOCATION, startsWith(pieces + "/")))
                .andReturn().getResponse().getHeader(HttpHeaders.LOCATION);
        envoyer(get(pieces), lecteur).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nom").value("bon de livraison.pdf"))
                .andExpect(jsonPath("$[0].typeMedia").value("application/pdf"))
                .andExpect(jsonPath("$[0].taille").value(PDF.length))
                .andExpect(jsonPath("$[0].empreinte").value(matchesPattern("[0-9a-f]{64}")))
                .andExpect(jsonPath("$[0].deposeeLe").isString());
        byte[] relu = envoyer(get(adresse), lecteur).andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, "application/pdf"))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, startsWith("attachment")))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(relu).isEqualTo(PDF);
        envoyer(get(pieces), ailleurs).andExpect(status().isNotFound());
        envoyer(get(adresse), ailleurs).andExpect(status().isNotFound());
        envoyer(get(pieces + "/" + UUID.randomUUID()), lecteur).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("finance.piece-jointe.introuvable"));
    }

    @Test
    void doitRefuserUnePieceActiveDUnAutreFormatAuDelaDuPlafondOuSurUneDemandeRefusee() throws Exception {
        // Arrange
        String demande = demandeEnEcart();
        String pieces = DEMANDES + "/" + demande + "/pieces-jointes";
        byte[] actif = "%PDF-1.7\n<< /OpenAction << /S /JavaScript /JS (x) >> >>\n%%EOF".getBytes(StandardCharsets.ISO_8859_1);
        byte[] png = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 0};

        // Act
        ResultActions refusActif = envoyer(post(pieces).param("nom", "piege.pdf").contentType("application/pdf").content(actif), acheteur);

        // Assert
        refusActif.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].code").value("finance.piece-jointe.contenu-actif"));
        envoyer(post(pieces).param("nom", "page.pdf").contentType("application/pdf").content("<html>".getBytes(StandardCharsets.UTF_8)),
                acheteur).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].code").value("finance.piece-jointe.format-invalide"));
        envoyer(post(pieces).param("nom", "page.html").contentType(MediaType.TEXT_HTML).content(png), acheteur)
                .andExpect(status().isUnsupportedMediaType());
        envoyer(post(pieces).param("nom", "photo.png").contentType(MediaType.IMAGE_PNG).content(png), lecteur)
                .andExpect(status().isForbidden());
        envoyer(post(DEMANDES + "/" + UUID.randomUUID() + "/pieces-jointes").param("nom", "photo.png").contentType(MediaType.IMAGE_PNG)
                .content(png), acheteur).andExpect(status().isNotFound());
        envoyer(post(pieces).param("nom", "photo-1.png").contentType(MediaType.IMAGE_PNG).content(png), acheteur).andExpect(status().isCreated());
        envoyer(post(pieces).param("nom", "photo-2.png").contentType(MediaType.IMAGE_PNG).content(png), acheteur).andExpect(status().isCreated());
        envoyer(post(pieces).param("nom", "photo-3.png").contentType(MediaType.IMAGE_PNG).content(png), acheteur).andExpect(status().isCreated());
        envoyer(post(pieces).param("nom", "photo-4.png").contentType(MediaType.IMAGE_PNG).content(png), acheteur).andExpect(status().isCreated());
        envoyer(post(pieces).param("nom", "photo-5.png").contentType(MediaType.IMAGE_PNG).content(png), acheteur).andExpect(status().isCreated());
        envoyer(post(pieces).param("nom", "photo-6.png").contentType(MediaType.IMAGE_PNG).content(png), acheteur)
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("finance.demande.plafond-pieces-jointes"));
        envoyer(post(DEMANDES + "/" + demande + "/emission").header(HttpHeaders.IF_MATCH, "\"0\""), verificatrice)
                .andExpect(status().isNoContent());
        envoyer(post(DEMANDES + "/" + demande + "/reponse").header(HttpHeaders.IF_MATCH, "\"1\""), acheteur,
                "{\"acceptee\": false, \"motif\": \"Prix conforme à la liste du fournisseur\"}").andExpect(status().isNoContent());
        envoyer(post(pieces).param("nom", "tardive.png").contentType(MediaType.IMAGE_PNG).content(png), acheteur)
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("finance.demande.pieces-jointes-closes"));
        envoyer(get(pieces), lecteur).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(5));
    }

    /** Jeton d'une personne rattachée au fournisseur donné (VF-46) : lecture du contrôle et réponse aux demandes émises à son nom. */
    private String rattache(UUID fournisseur) {
        String[] permissions = {"finance.controle.lire", "finance.controle.repondre"};
        return Jetons.porteurRattache(jeu.locataire, fournisseur, permissions);
    }

    private String emise() throws Exception {
        String demande = demandeEnEcart();
        envoyer(post(DEMANDES + "/" + demande + "/emission").header(HttpHeaders.IF_MATCH, "\"0\""), verificatrice)
                .andExpect(status().isNoContent());
        return demande;
    }

    @Test
    void doitLaisserLeFournisseurRepondreParLePortailASesSeulesDemandesEtAviserLesDestinataires() throws Exception {
        // Arrange
        proprietaire().sql("INSERT INTO notification.destinataires (locataire_id, par_type) VALUES (:l, "
                + "'{\"REPONSE_FOURNISSEUR\": [\"achats@exemple.ca\"]}'::jsonb)").param("l", jeu.locataire).update();
        String demande = emise();
        String duSud = rattache(jeu.sud);
        envoyer(post(DEMANDES + "/" + demande + "/reponse").header(HttpHeaders.IF_MATCH, "\"1\""), duSud,
                "{\"acceptee\": true}").andExpect(status().isNotFound());
        String duNord = rattache(jeu.nord);

        // Act
        ResultActions reponse = envoyer(post(DEMANDES + "/" + demande + "/reponse").header(HttpHeaders.IF_MATCH, "\"1\""), duNord,
                "{\"acceptee\": false, \"motif\": \"Prix déjà crédité sur la facture suivante\"}");

        // Assert
        reponse.andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"2\""));
        envoyer(post(DEMANDES + "/" + demande + "/reponse").header(HttpHeaders.IF_MATCH, "\"1\""), acheteur, "{\"acceptee\": true}")
                .andExpect(status().isConflict());
        envoyer(get(DEMANDES + "/" + demande), duNord).andExpect(status().isOk())
                .andExpect(jsonPath("$.demande.etat").value("REFUSEE"))
                .andExpect(jsonPath("$.actes.reponse.canal").value("PORTAIL_FOURNISSEUR"))
                .andExpect(jsonPath("$.actes.reponse.motifRefus").value("Prix déjà crédité sur la facture suivante"));
        assertThat(proprietaire().sql("SELECT count(*) FROM notification.notification WHERE locataire_id = :l AND type = 'REPONSE_FOURNISSEUR'")
                .param("l", jeu.locataire).query(Long.class).single()).isEqualTo(1L);
    }

    @Test
    void doitConsignerLaReponseDeLAcheteurPuisAppliquerLeParametreDuTenant() throws Exception {
        // Arrange
        String consignee = emise();
        envoyer(post(DEMANDES + "/" + consignee + "/reponse").header(HttpHeaders.IF_MATCH, "\"1\""), acheteur, "{\"acceptee\": true}")
                .andExpect(status().isNoContent());
        envoyer(put(CONTROLE + "/parametres").header(HttpHeaders.IF_MATCH, "\"0\""), acheteur,
                "{\"tolerancePourcentage\": 0, \"toleranceMontant\": 0, \"reponseDemandes\": \"TOUS\"}")
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("reponseDemandes"));
        envoyer(put(CONTROLE + "/parametres").header(HttpHeaders.IF_MATCH, "\"0\""), acheteur,
                "{\"tolerancePourcentage\": 0, \"toleranceMontant\": 0, \"reponseDemandes\": \"ACHETEUR\"}")
                .andExpect(status().isNoContent());
        String duNord = rattache(jeu.nord);

        // Act
        ResultActions refus = envoyer(post(DEMANDES + "/" + consignee + "/reponse").header(HttpHeaders.IF_MATCH, "\"2\""), duNord,
                "{\"acceptee\": false, \"motif\": \"Non\"}");

        // Assert
        refus.andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("finance.demande.canal-refuse"));
        envoyer(get(DEMANDES + "/" + consignee), lecteur).andExpect(jsonPath("$.actes.reponse.canal").value("CONSIGNEE"));
        envoyer(get(CONTROLE + "/parametres"), lecteur).andExpect(status().isOk())
                .andExpect(jsonPath("$.reponseDemandes").value("ACHETEUR"));
        envoyer(post(DEMANDES + "/" + consignee + "/reponse").header(HttpHeaders.IF_MATCH, "\"2\""), lecteur, "{\"acceptee\": true}")
                .andExpect(status().isForbidden());
    }

    @Test
    void doitContrepasserAuJournalLeCreditRefuseALaDateDeSonEmission() throws Exception {
        // Arrange
        String demande = emise();

        // Act
        ResultActions refus = envoyer(post(DEMANDES + "/" + demande + "/reponse").header(HttpHeaders.IF_MATCH, "\"1\""), acheteur,
                "{\"acceptee\": false, \"motif\": \"Prix révisé au contrat\"}");

        // Assert
        refus.andExpect(status().isNoContent());
        assertThat(ecritures(demande)).containsExactly("DEMANDE AJUSTEMENT -12.00 CAD", "REPONSE AJUSTEMENT 12.00 CAD");
        assertThat(datesDEffetALEmission(demande)).isTrue();
        envoyer(get(FINANCE + "/budgets/ecritures").param("exercice", String.valueOf(exerciceDeLEmission(demande))), acheteurBudget())
                .andExpect(status().isOk()).andExpect(jsonPath("$.elements[?(@.source == 'REPONSE')].reference")
                        .value(org.hamcrest.Matchers.contains(matchesPattern("CR-\\d{4}-0001"))));
    }

    @Test
    void doitNeRienContrepasserQuandUnAutreFournisseurRepond() throws Exception {
        // Arrange
        String demande = emise();

        // Act
        ResultActions refus = envoyer(post(DEMANDES + "/" + demande + "/reponse").header(HttpHeaders.IF_MATCH, "\"1\""),
                rattache(jeu.sud), "{\"acceptee\": false, \"motif\": \"Non\"}");

        // Assert
        refus.andExpect(status().isNotFound());
        assertThat(ecritures(demande)).containsExactly("DEMANDE AJUSTEMENT -12.00 CAD");
    }

    @Test
    void doitNeRienContrepasserDeuxFoisQuandLaReponseEstRejouee() throws Exception {
        // Arrange
        String demande = emise();
        envoyer(post(DEMANDES + "/" + demande + "/reponse").header(HttpHeaders.IF_MATCH, "\"1\""), acheteur,
                "{\"acceptee\": false, \"motif\": \"Prix révisé au contrat\"}").andExpect(status().isNoContent());
        ReponseFournisseurDonnee rejouee = new ReponseFournisseurDonnee(new LocataireId(jeu.locataire), UUID.fromString(demande),
                "CR-2026-0001", "CONSIGNEE", emiseLe(demande), new ReponseFournisseurDonnee.Ecart(jeu.site, true, new BigDecimal("12.00"),
                "CAD", emiseLe(demande)));

        // Act
        imputations.contrepasser(rejouee);

        // Assert
        assertThat(ecritures(demande)).containsExactly("DEMANDE AJUSTEMENT -12.00 CAD", "REPONSE AJUSTEMENT 12.00 CAD");
        assertThat(proprietaire().sql("SELECT count(*) FROM finance.imputation_en_echec WHERE locataire_id = :l")
                .param("l", jeu.locataire).query(Long.class).single()).isZero();
    }

    @Test
    void doitNeContrepasserQueLEcartDUneAcceptationPartielle() throws Exception {
        // Arrange
        String demande = emise();

        // Act
        ResultActions partielle = envoyer(post(DEMANDES + "/" + demande + "/reponse").header(HttpHeaders.IF_MATCH, "\"1\""), acheteur,
                "{\"acceptee\": true, \"montantAccepte\": 8}");

        // Assert
        partielle.andExpect(status().isNoContent());
        envoyer(get(DEMANDES + "/" + demande), lecteur).andExpect(status().isOk())
                .andExpect(jsonPath("$.demande.etat").value("ACCEPTEE"))
                .andExpect(jsonPath("$.actes.reponse.montantAccepte").value(8.0));
        assertThat(ecritures(demande)).containsExactly("DEMANDE AJUSTEMENT -12.00 CAD", "REPONSE AJUSTEMENT 4.00 CAD");
    }

    @Test
    void doitRefuserUnMontantAccepteAuDelaDuMontantDemandeSansRienContrepasser() throws Exception {
        // Arrange
        String demande = emise();

        // Act
        ResultActions refus = envoyer(post(DEMANDES + "/" + demande + "/reponse").header(HttpHeaders.IF_MATCH, "\"1\""), acheteur,
                "{\"acceptee\": true, \"montantAccepte\": 12.01}");

        // Assert
        refus.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].champ").value("montantAccepte"))
                .andExpect(jsonPath("$.erreurs[0].code").value("finance.demande.montant-accepte-invalide"));
        assertThat(ecritures(demande)).containsExactly("DEMANDE AJUSTEMENT -12.00 CAD");
    }

    @Test
    void doitNeRienContrepasserDUneAcceptationTotale() throws Exception {
        // Arrange
        String demande = emise();

        // Act
        ResultActions acceptee = envoyer(post(DEMANDES + "/" + demande + "/reponse").header(HttpHeaders.IF_MATCH, "\"1\""), acheteur,
                "{\"acceptee\": true}");

        // Assert
        acceptee.andExpect(status().isNoContent());
        envoyer(get(DEMANDES + "/" + demande), lecteur).andExpect(jsonPath("$.actes.reponse.montantAccepte").value(nullValue()));
        assertThat(ecritures(demande)).containsExactly("DEMANDE AJUSTEMENT -12.00 CAD");
    }

    @Test
    void doitProposerLaDeviseDeTenueDuTenantALaSaisieDUneFacture() throws Exception {
        // Arrange
        envoyer(put(FINANCE + "/parametres").header(HttpHeaders.IF_MATCH, "\"0\""), acheteur, "{\"deviseTenue\": \"USD\"}")
                .andExpect(status().isNoContent());

        // Act
        ResultActions references = envoyer(get(CONTROLE + "/references"), lecteur);

        // Assert
        references.andExpect(status().isOk()).andExpect(jsonPath("$.parametres.devise").value("USD"));
    }

    /** Écritures du journal nées de la demande : source, nature, montant et devise, dans l'ordre des sources. */
    private java.util.List<String> ecritures(String demande) {
        return proprietaire().sql("""
                SELECT source || ' ' || nature || ' ' || montant || ' ' || devise FROM finance.ecriture
                WHERE locataire_id = :l AND fait_id = :d ORDER BY source
                """).param("l", jeu.locataire).param("d", UUID.fromString(demande)).query(String.class).list();
    }

    /** Vrai si toutes les écritures de la demande sont datées du jour UTC de son émission. */
    private boolean datesDEffetALEmission(String demande) {
        return proprietaire().sql("""
                SELECT bool_and(e.date_effet = (d.emise_le AT TIME ZONE 'UTC')::date) FROM finance.ecriture e
                JOIN finance.demande_ajustement d ON d.locataire_id = e.locataire_id AND d.id = e.fait_id
                WHERE e.locataire_id = :l AND e.fait_id = :d
                """).param("l", jeu.locataire).param("d", UUID.fromString(demande)).query(Boolean.class).single();
    }

    private Instant emiseLe(String demande) {
        return proprietaire().sql("SELECT emise_le FROM finance.demande_ajustement WHERE locataire_id = :l AND id = :d")
                .param("l", jeu.locataire).param("d", UUID.fromString(demande)).query(java.time.OffsetDateTime.class).single().toInstant();
    }

    private int exerciceDeLEmission(String demande) {
        return proprietaire().sql("""
                SELECT extract(year FROM emise_le AT TIME ZONE 'UTC')::int FROM finance.demande_ajustement WHERE locataire_id = :l AND id = :d
                """).param("l", jeu.locataire).param("d", UUID.fromString(demande)).query(Integer.class).single();
    }

    private String acheteurBudget() {
        return Jetons.porteur(jeu.locataire, "finance.budget.lire");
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
