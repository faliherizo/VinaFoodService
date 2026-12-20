package ca.vinaitsolution.vinafoodservice.integration.api;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.evenement.BonDeCommandeEmis;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.ServirEchangesDusCommande;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.ServirEchangesDusGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.signature.adaptateur.SignaturesAvisAdaptateur;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Échanges fournisseurs de bout en bout sur PostgreSQL réel (VF-28, EF-09, EF-37, EF-41) : réglage d'un connecteur sur la version lue,
 * hôtes autorisés, tirage des prix appliqué par la tarification, bon programmé à l'émission puis envoyé, avis de livraison signé reçu,
 * rattaché, comparé et consulté ; refus par défaut, portée sur tout le tenant, signature exigée. Données FICTIVES.
 */
class EchangesFournisseursControllerTest extends IntegrationPostgres {

    /** Tenant dont application-test.yml porte le secret d'essai {@code fournisseur-essai} (aucun secret réel). */
    private static final UUID TENANT_SIGNE = UUID.fromString("0f28a5e0-0000-4000-8000-000000000028");
    private static final String SECRET = "secret-essai-avis-livraison";
    private static final String RACINE = "/api/v1/integration";
    private static final String AVIS = RACINE + "/avis-livraison";

    private final UUID locataire = TENANT_SIGNE;
    private final String administrateur = Jetons.porteur(locataire, "integration.lire", "integration.connecter");
    private final String lecteur = Jetons.porteur(locataire, "integration.lire");

    @Autowired
    private ApplicationEventPublisher evenements;

    @Autowired
    private ServirEchangesDusGestionnaire servir;

    @Test
    void doitReglerUnConnecteurPuisTirerLesPrixAppliquesParLaTarification() throws Exception {
        // Arrange
        UUID fournisseur = fournisseurEtArticle();
        regler(fournisseur, "{\"protocole\":\"demonstration\",\"capacites\":[\"PRIX\",\"BONS\"],\"frequenceHeures\":0,\"actif\":true}",
                "\"0\"").andExpect(status().isOk()).andExpect(header().string(HttpHeaders.ETAG, "\"1\""));

        // Act
        ResultActions tirage = envoyer(post(RACINE + "/fournisseurs/" + fournisseur + "/connecteur/tirage"), administrateur);

        // Assert
        tirage.andExpect(status().isOk()).andExpect(jsonPath("$.type").value("PRIX")).andExpect(jsonPath("$.liste.lignes").value(2));
        envoyer(get(RACINE + "/fournisseurs/" + fournisseur + "/connecteur"), lecteur).andExpect(status().isOk())
                .andExpect(jsonPath("$.reglage.protocole").value("demonstration")).andExpect(jsonPath("$.sante.dernierSucces").value(notNullValue()));
        envoyer(get(RACINE + "/echanges?fournisseur=" + fournisseur), lecteur).andExpect(jsonPath("$.elements[0].type").value("PRIX"));
        envoyer(get(RACINE + "/connecteurs?taille=100"), lecteur).andExpect(status().isOk())
                .andExpect(jsonPath("$.elements[?(@.fournisseur == '" + fournisseur + "')].fournisseurNom").value(contains("Distribution fictive")));
    }

    @Test
    void doitRefuserUneAdresseHorsDesHotesAutorisesPuisLAccepterUneFoisLHoteAutorise() throws Exception {
        // Arrange
        UUID fournisseur = fournisseurEtArticle();
        String corps = "{\"protocole\":\"rest-json\",\"adresse\":\"https://api.fournisseur-fictif.example/v1\",\"secret\":\"fournisseur-essai\","
                + "\"capacites\":[\"BONS\"],\"actif\":true}";
        regler(fournisseur, corps, "\"0\"").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].code").value("integration.echanges.hote-non-autorise"));
        String version = envoyer(get(RACINE + "/hotes-autorises"), lecteur).andReturn().getResponse().getHeader(HttpHeaders.ETAG);
        envoyer(put(RACINE + "/hotes-autorises").header(HttpHeaders.IF_MATCH, version), administrateur,
                "{\"hotes\":[\"api.fournisseur-fictif.example\",\"*.autre-fictif.example\"]}").andExpect(status().isOk());

        // Act
        ResultActions reglage = regler(fournisseur, corps, "\"0\"");

        // Assert
        reglage.andExpect(status().isOk()).andExpect(jsonPath("$.reglage.secret").value("fournisseur-essai"))
                .andExpect(jsonPath("$.reglage.adresse").value("https://api.fournisseur-fictif.example/v1"));
    }

    @Test
    void doitListerLesStrategiesEtLesFournisseursConnectables() throws Exception {
        // Arrange
        UUID fournisseur = fournisseurEtArticle();

        // Act
        ResultActions protocoles = envoyer(get(RACINE + "/protocoles"), lecteur);

        // Assert
        protocoles.andExpect(status().isOk()).andExpect(jsonPath("$").value(contains("demonstration", "rest-json")));
        envoyer(get(RACINE + "/fournisseurs-connectables"), lecteur).andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == '" + fournisseur + "')].nom").value(contains("Distribution fictive")));
    }

    @Test
    void doitRefuserParDefautSansPermissionEtHorsDeToutLeTenant() throws Exception {
        // Arrange
        String sansPermission = Jetons.porteur(locataire, "approvisionnement.lire");
        String limite = Jetons.porteurLimite(locataire, UUID.randomUUID(), "integration.lire", "integration.connecter");

        // Act
        ResultActions refus = envoyer(get(RACINE + "/connecteurs"), sansPermission);

        // Assert
        refus.andExpect(status().isForbidden());
        envoyer(get(RACINE + "/connecteurs"), limite).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("integration.echanges.portee-refusee"));
        envoyer(put(RACINE + "/hotes-autorises").header(HttpHeaders.IF_MATCH, "\"0\""), lecteur, "{\"hotes\":[]}")
                .andExpect(status().isForbidden());
    }

    @Test
    void doitRendreIntrouvableLeConnecteurDUnFournisseurNonRegle() throws Exception {
        // Act
        ResultActions reponse = envoyer(get(RACINE + "/fournisseurs/" + UUID.randomUUID() + "/connecteur"), lecteur);

        // Assert
        reponse.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("integration.echanges.connecteur-introuvable"));
    }

    @Test
    void doitProgrammerLeBonEmisPuisLEnvoyerParLeConnecteur() throws Exception {
        // Arrange
        UUID fournisseur = fournisseurEtArticle();
        regler(fournisseur, "{\"protocole\":\"demonstration\",\"capacites\":[\"BONS\"],\"actif\":true}", "\"0\"")
                .andExpect(status().isOk());
        Commande commande = commandeEnvoyee(fournisseur);
        evenements.publishEvent(new BonDeCommandeEmis(new LocataireId(locataire), commande.id(), Optional.empty()));
        evenements.publishEvent(new BonDeCommandeEmis(new LocataireId(locataire), commande.id(), Optional.empty()));

        // Act
        servir.traiter(new ServirEchangesDusCommande(new LocataireId(locataire)));

        // Assert
        String envois = envoyer(get(RACINE + "/envois-bons?etat=ENVOYE&taille=100"), lecteur).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(JsonPath.<List<String>>read(envois,
                "$.elements[?(@.numeroCommande == '" + commande.numero() + "')].suivi.etat")).containsExactly("ENVOYE");
    }

    @Test
    void doitEprouverLaConnexionDUnConnecteurSansRienEchanger() throws Exception {
        // Arrange
        UUID fournisseur = fournisseurEtArticle();
        regler(fournisseur, "{\"protocole\":\"demonstration\",\"capacites\":[\"PRIX\"],\"actif\":true}", "\"0\"")
                .andExpect(status().isOk());

        // Act
        ResultActions essai = envoyer(post(RACINE + "/fournisseurs/" + fournisseur + "/connecteur/test"), administrateur);

        // Assert
        essai.andExpect(status().isOk()).andExpect(jsonPath("$.type").value("TEST")).andExpect(jsonPath("$.resultat").value("SUCCES"));
    }

    @Test
    void doitRelancerUnEnvoiAbandonne() throws Exception {
        // Arrange
        UUID fournisseur = fournisseurEtArticle();
        UUID envoi = UUID.randomUUID();
        proprietaire().sql("""
                        INSERT INTO integration.envoi_bon (locataire_id, id, fournisseur_id, commande_id, numero_commande, contenu, etat, essais,
                            dernier_code, programme_le)
                        VALUES (:l, :id, :f, :c, 'C-2026-0099', '{}', 'ABANDONNE', 6, 'integration.echanges.reseau', now())""")
                .param("l", locataire).param("id", envoi).param("f", fournisseur).param("c", UUID.randomUUID()).update();

        // Act
        ResultActions relance = envoyer(post(RACINE + "/envois-bons/" + envoi + "/relance"), administrateur);

        // Assert
        relance.andExpect(status().isNoContent());
        envoyer(post(RACINE + "/envois-bons/" + envoi + "/relance"), administrateur).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("integration.echanges.envoi-non-relancable"));
    }

    @Test
    void doitRefuserDeRelancerUnEnvoiInconnuOuUnEtatInvalide() throws Exception {
        // Act
        ResultActions relance = envoyer(post(RACINE + "/envois-bons/" + UUID.randomUUID() + "/relance"), administrateur);

        // Assert
        relance.andExpect(status().isNotFound());
        envoyer(get(RACINE + "/envois-bons?etat=PERDU"), lecteur).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].code").value("integration.echanges.etat-invalide"));
    }

    @Test
    void doitRecevoirUnAvisSigneLeComparerEtLeRendreConsultable() throws Exception {
        // Arrange
        UUID fournisseur = connecteurAvis();
        Commande commande = commandeEnvoyee(fournisseur);
        String corps = "{\"numeroAvis\":\"ASN-" + commande.numero() + "\",\"numeroCommande\":\"" + commande.numero() + "\","
                + "\"livraisonPrevue\":\"2026-12-08\",\"lignes\":[{\"codeProduit\":\"DN-44120\",\"quantite\":2},"
                + "{\"codeProduit\":\"DN-90000\",\"quantite\":1,\"remplace\":\"DN-20410\"}]}";

        // Act
        ResultActions reception = recevoir(fournisseur, corps, Instant.now(), SECRET);

        // Assert
        reception.andExpect(status().isOk()).andExpect(jsonPath("$.conforme").value(false)).andExpect(jsonPath("$.ecarts").value(2))
                .andExpect(jsonPath("$.dejaRecu").value(false));
        recevoir(fournisseur, corps, Instant.now(), SECRET).andExpect(status().isOk()).andExpect(jsonPath("$.dejaRecu").value(true));
        String id = JsonPath.read(envoyer(get(AVIS + "?commande=" + commande.numero()), lecteur).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(), "$.elements[0].id");
        envoyer(get(AVIS + "/" + id), Jetons.porteur(locataire, "integration.avis.lire")).andExpect(status().isOk())
                .andExpect(jsonPath("$.ecarts[*].type").value(containsInAnyOrder("QUANTITE", "SUBSTITUTION")))
                .andExpect(jsonPath("$.livraisonPrevue").value("2026-12-08"));
    }

    @Test
    void doitProposerALaReceptionLeDernierAvisAvecLotEtPeremptionPuisPlusUneFoisAttestee() throws Exception {
        // Arrange
        // Un premier avis, puis un second, plus récent, qui annonce lot et péremption (VF-53).
        UUID fournisseur = connecteurAvis();
        Commande commande = commandeEnvoyee(fournisseur);
        recevoir(fournisseur, "{\"numeroAvis\":\"ASN-A-" + commande.numero() + "\",\"numeroCommande\":\"" + commande.numero() + "\","
                + "\"lignes\":[{\"codeProduit\":\"DN-44120\",\"quantite\":3}]}", Instant.now(), SECRET).andExpect(status().isOk());
        recevoir(fournisseur, "{\"numeroAvis\":\"ASN-B-" + commande.numero() + "\",\"numeroCommande\":\"" + commande.numero() + "\","
                + "\"lignes\":[{\"codeProduit\":\"DN-44120\",\"quantite\":2,\"lot\":\"L-2611\",\"peremption\":\"2027-01-15\"}]}",
                Instant.now(), SECRET).andExpect(status().isOk());
        String chef = Jetons.porteur(locataire, "approvisionnement.lire");
        String reception = "/api/v1/approvisionnement/commandes/" + commande.id() + "/reception";

        // Act
        ResultActions lue = envoyer(get(reception), chef);

        // Assert
        lue.andExpect(status().isOk()).andExpect(jsonPath("$.avisLivraison.numero").value("ASN-B-" + commande.numero()))
                .andExpect(jsonPath("$.avisLivraison.conforme").value(false))
                .andExpect(jsonPath("$.avisLivraison.ecarts[0].type").value("QUANTITE"))
                .andExpect(jsonPath("$.avisLivraison.ecarts[0].commandee.codeProduit").value("DN-44120"))
                .andExpect(jsonPath("$.avisLivraison.ecarts[0].annoncee.lot").value("L-2611"))
                .andExpect(jsonPath("$.avisLivraison.ecarts[0].annoncee.peremption").value("2027-01-15"))
                .andExpect(jsonPath("$.avisLivraison.ecarts[1].type").value("MANQUANT"));
        proprietaire().sql("""
                        INSERT INTO approvisionnement.reception (locataire_id, id, commande_id, bon_livraison, livree_le, etat, version,
                            commencee_par, commencee_le, modifie_par, modifie_le, attestee_par, attestee_le)
                        VALUES (:l, :id, :c, 'BL-1', DATE '2026-12-08', 'ATTESTEE', 3, 'essai', now(), 'essai', now(), 'essai', now())""")
                .param("l", locataire).param("id", UUID.randomUUID()).param("c", commande.id()).update();
        envoyer(get(reception), chef).andExpect(status().isOk()).andExpect(jsonPath("$.etat").value("ATTESTEE"))
                .andExpect(jsonPath("$.avisLivraison").doesNotExist());
    }

    @Test
    void doitRefuserUnAvisAuLotMalForme() throws Exception {
        // Arrange
        UUID fournisseur = connecteurAvis();
        Commande commande = commandeEnvoyee(fournisseur);

        // Act
        ResultActions refus = recevoir(fournisseur, "{\"numeroAvis\":\"ASN-L\",\"numeroCommande\":\"" + commande.numero() + "\","
                + "\"lignes\":[{\"codeProduit\":\"DN-44120\",\"quantite\":2,\"lot\":\"<lot>\"}]}", Instant.now(), SECRET);

        // Assert
        refus.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].code").value("integration.echanges.avis-lot-invalide"));
    }

    @Test
    void doitRefuserUnAvisMalSigneOuPerime() throws Exception {
        // Arrange
        UUID fournisseur = connecteurAvis();
        String corps = "{\"numeroAvis\":\"ASN-1\",\"numeroCommande\":\"C-2026-0001\",\"lignes\":[{\"codeProduit\":\"DN-1\",\"quantite\":1}]}";

        // Act
        ResultActions falsifie = recevoir(fournisseur, corps, Instant.now(), "autre-secret");

        // Assert
        falsifie.andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("integration.echanges.avis-non-authentifie"));
        recevoir(fournisseur, corps, Instant.now().minusSeconds(600), SECRET).andExpect(status().isUnauthorized());
        mvc.perform(post(AVIS).contentType(MediaType.APPLICATION_JSON).content(corps)).andExpect(status().isUnauthorized());
    }

    @Test
    void doitRefuserUnAvisSigneIllisibleOuSansCommande() throws Exception {
        // Arrange
        UUID fournisseur = connecteurAvis();

        // Act
        ResultActions illisible = recevoir(fournisseur, "{\"numeroAvis\":\"ASN-2\",\"inconnu\":1}", Instant.now(), SECRET);

        // Assert
        illisible.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].code").value("integration.echanges.avis-illisible"));
        recevoir(fournisseur, "{\"numeroAvis\":\"ASN-3\",\"numeroCommande\":\"C-2026-999999\",\"lignes\":[{\"codeProduit\":\"DN-1\","
                + "\"quantite\":1}]}", Instant.now(), SECRET).andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("integration.echanges.avis-commande-inconnue"));
        envoyer(get(AVIS + "/" + UUID.randomUUID()), lecteur).andExpect(status().isNotFound());
    }

    private record Commande(UUID id, String numero) {
    }

    private UUID connecteurAvis() throws Exception {
        UUID fournisseur = fournisseurEtArticle();
        regler(fournisseur, "{\"protocole\":\"demonstration\",\"secret\":\"fournisseur-essai\",\"capacites\":[\"AVIS\"],\"actif\":true}",
                "\"0\"").andExpect(status().isOk());
        return fournisseur;
    }

    private ResultActions recevoir(UUID fournisseur, String corps, Instant le, String secret) throws Exception {
        byte[] octets = corps.getBytes(StandardCharsets.UTF_8);
        String horodatage = Long.toString(le.getEpochSecond());
        return mvc.perform(post(AVIS).contentType(MediaType.APPLICATION_JSON).content(octets)
                .header("X-Vinafood-Locataire", locataire.toString()).header("X-Vinafood-Fournisseur", fournisseur.toString())
                .header("X-Vinafood-Horodatage", horodatage)
                .header("X-Vinafood-Signature", "sha256=" + HexFormat.of().formatHex(SignaturesAvisAdaptateur.signer(secret, horodatage, octets))));
    }

    private ResultActions regler(UUID fournisseur, String corps, String version) throws Exception {
        return envoyer(put(RACINE + "/fournisseurs/" + fournisseur + "/connecteur").header(HttpHeaders.IF_MATCH, version), administrateur,
                corps);
    }

    private UUID fournisseurEtArticle() {
        UUID fournisseur = UUID.randomUUID();
        UUID denree = UUID.randomUUID();
        proprietaire().sql("INSERT INTO organisation.partenaire (locataire_id, id, nature, code, nom) VALUES (:l, :id, 'FOURNISSEUR', "
                + ":code, 'Distribution fictive')").param("l", locataire).param("id", fournisseur)
                .param("code", "DIST-" + fournisseur.toString().substring(0, 8)).update();
        proprietaire().sql("INSERT INTO catalogue.denree (locataire_id, id, code, nom, categorie_id, unite_principale_id, modifie_par) "
                        + "VALUES (:l, :id, :code, 'Poitrine de poulet', :c, :u, 'essai')").param("l", locataire).param("id", denree)
                .param("code", "DN-" + denree.toString().substring(0, 8)).param("c", UUID.randomUUID()).param("u", UUID.randomUUID())
                .update();
        proprietaire().sql("INSERT INTO catalogue.article_fournisseur (locataire_id, id, denree_id, fournisseur_id, code_produit, format, "
                        + "unite_commande_id, facteur, est_actif) VALUES (:l, :id, :d, :f, 'DN-44120', 'Caisse', :u, 12, TRUE)")
                .param("l", locataire).param("id", UUID.randomUUID()).param("d", denree).param("f", fournisseur)
                .param("u", UUID.randomUUID()).update();
        return fournisseur;
    }

    private Commande commandeEnvoyee(UUID fournisseur) {
        UUID id = UUID.randomUUID();
        String numero = "C-2026-" + ThreadLocalRandom.current().nextInt(100_000, 999_999);
        proprietaire().sql("""
                        INSERT INTO approvisionnement.commande (locataire_id, id, numero, site_id, fournisseur_id, periode_du, periode_au,
                            livraison_le, etat, version, prepare_par, prepare_le, modifie_par, modifie_le, soumis_par, soumis_le, decide_par,
                            decide_le, envoyee_le)
                        VALUES (:l, :id, :numero, :site, :f, DATE '2026-12-07', DATE '2026-12-13', DATE '2026-12-08', 'ENVOYEE', 2,
                            'essai', now(), 'essai', now(), 'essai', now(), 'autre', now(), now())""")
                .param("l", locataire).param("id", id).param("numero", numero).param("site", UUID.randomUUID()).param("f", fournisseur)
                .update();
        proprietaire().sql("""
                        INSERT INTO approvisionnement.ligne_commande (locataire_id, commande_id, denree_id, denree_nom, unite_id, article_id,
                            code_produit, format, facteur, besoin_menus, stock, en_attente, proposee, commandee, prix)
                        VALUES (:l, :c, :d1, 'Poitrine de poulet', :u, :a1, 'DN-44120', 'Caisse', 18, 50, 0, 0, 3, 3, 88),
                               (:l, :c, :d2, 'Riz fictif', :u, :a2, 'DN-20410', 'Sac', 10, 10, 0, 0, 1, 1, 23),
                               (:l, :c, :d3, 'Lentilles fictives', :u, :a3, 'DN-30000', 'Sac', 10, 0, 0, 0, 0, 0, 12)""")
                .param("l", locataire).param("c", id).param("d1", UUID.randomUUID()).param("d2", UUID.randomUUID())
                .param("d3", UUID.randomUUID()).param("u", UUID.randomUUID()).param("a1", UUID.randomUUID())
                .param("a2", UUID.randomUUID()).param("a3", UUID.randomUUID()).update();
        return new Commande(id, numero);
    }

    private ResultActions envoyer(MockHttpServletRequestBuilder requete, String jeton) throws Exception {
        return mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, jeton));
    }

    private ResultActions envoyer(MockHttpServletRequestBuilder requete, String jeton, String corps) throws Exception {
        return mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON).content(corps));
    }
}
