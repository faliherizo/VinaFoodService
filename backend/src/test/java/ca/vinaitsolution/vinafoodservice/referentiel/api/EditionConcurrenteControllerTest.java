package ca.vinaitsolution.vinafoodservice.referentiel.api;

import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CyclicBarrier;

import static ca.vinaitsolution.vinafoodservice.referentiel.api.CatalogueControllerTest.CATALOGUES;
import static ca.vinaitsolution.vinafoodservice.referentiel.api.CatalogueControllerTest.PREPARATIONS;
import static ca.vinaitsolution.vinafoodservice.referentiel.api.CatalogueControllerTest.idCree;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * VM-03 / EF-03 (DV-2.2) de bout en bout sur PostgreSQL réel : deux sessions éditent le même catalogue ; la lecture reste
 * possible ; la seconde écriture concurrente reçoit 409 nommant l'auteur de la version courante (ADR 0040).
 */
class EditionConcurrenteControllerTest extends IntegrationPostgres {

    private static final String LIBELLES_A = "{\"libelles\": {\"fr-CA\": \"Préparations de A\"}}";
    private static final String LIBELLES_B = "{\"libelles\": {\"fr-CA\": \"Préparations de B\"}}";
    private static final String[] PERMISSIONS_A = {"referentiel.lire", "referentiel.administrer"};
    private static final String[] PERMISSIONS_B = {"referentiel.lire", "referentiel.administrer", "identite.lire"};

    private final UUID locataire = UUID.randomUUID();
    private final String sessionA = Jetons.porteur(locataire, PERMISSIONS_A);
    private final String sessionB = Jetons.porteur(locataire, PERMISSIONS_B);

    @Test
    void doitLaisserLireLaVersionCouranteAvecSonEtiquette() throws Exception {
        // Arrange
        String catalogue = creerParA();

        // Act
        ResultActions reponse = lire(sessionB, catalogue);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(header().string(HttpHeaders.ETAG, "\"0\""))
                .andExpect(jsonPath("$.code").value("type-preparation"))
                .andExpect(jsonPath("$.version").value(0));
    }

    @Test
    void doitRendreLaNouvelleEtiquetteApresUneModification() throws Exception {
        // Arrange
        String catalogue = creerParA();

        // Act
        ResultActions reponse = modifier(sessionA, catalogue, "\"0\"", LIBELLES_A);

        // Assert
        reponse.andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"1\""));
    }

    @Test
    void doitRefuserLaSecondeEcritureConcurrenteEnNommantLAuteurDeLaVersionCourante() throws Exception {
        // Arrange
        String catalogue = creerParA();
        nommer(PERMISSIONS_A, "Dre Alice Tremblay");
        lire(sessionB, catalogue).andExpect(header().string(HttpHeaders.ETAG, "\"0\""));
        modifier(sessionA, catalogue, "\"0\"", LIBELLES_A).andExpect(status().isNoContent());

        // Act
        ResultActions reponse = modifier(sessionB, catalogue, "\"0\"", LIBELLES_B);

        // Assert
        reponse.andExpect(status().isConflict())
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_PROBLEM_JSON_VALUE))
                .andExpect(jsonPath("$.type").value("urn:vinafood:probleme:commun.conflit.modification-concurrente"))
                .andExpect(jsonPath("$.code").value("commun.conflit.modification-concurrente"))
                .andExpect(jsonPath("$.auteur").value("Dre Alice Tremblay"))
                .andExpect(jsonPath("$.modifieLe").isString())
                .andExpect(jsonPath("$.version").doesNotExist())
                .andExpect(jsonPath("$.libelles").doesNotExist());
    }

    @Test
    void doitLaisserLireLaVersionDeLAuteurApresLeConflitPuisAccepterLaSaisieSurCetteVersion() throws Exception {
        // Arrange
        String catalogue = creerParA();
        modifier(sessionA, catalogue, "\"0\"", LIBELLES_A).andExpect(status().isNoContent());
        modifier(sessionB, catalogue, "\"0\"", LIBELLES_B).andExpect(status().isConflict());
        lire(sessionB, catalogue).andExpect(header().string(HttpHeaders.ETAG, "\"1\""))
                .andExpect(jsonPath("$.libelles.fr-CA").value("Préparations de A"));

        // Act
        ResultActions reponse = modifier(sessionB, catalogue, "\"1\"", LIBELLES_B);

        // Assert
        reponse.andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"2\""));
        lire(sessionA, catalogue).andExpect(jsonPath("$.libelles.fr-CA").value("Préparations de B"));
    }

    @Test
    void doitNAccepterQuUneDeDeuxEcrituresSimultaneesSurLaMemeVersion() throws Exception {
        // Arrange
        String catalogue = creerParA();
        CyclicBarrier depart = new CyclicBarrier(2);

        // Act
        List<Integer> statuts = List.of(
                        CompletableFuture.supplyAsync(() -> modifierAuDepart(depart, sessionA, catalogue, LIBELLES_A)),
                        CompletableFuture.supplyAsync(() -> modifierAuDepart(depart, sessionB, catalogue, LIBELLES_B)))
                .stream().map(CompletableFuture::join).sorted().toList();

        // Assert
        assertThat(statuts).containsExactly(204, 409);
        lire(sessionA, catalogue).andExpect(header().string(HttpHeaders.ETAG, "\"1\""));
    }

    @Test
    void doitExigerLaVersionLueParUn428() throws Exception {
        // Arrange
        String catalogue = creerParA();

        // Act
        ResultActions reponse = mvc.perform(put(CATALOGUES + "/" + catalogue).header(HttpHeaders.AUTHORIZATION, sessionA)
                .contentType(MediaType.APPLICATION_JSON).content(LIBELLES_A));

        // Assert
        reponse.andExpect(status().isPreconditionRequired())
                .andExpect(jsonPath("$.code").value("commun.conflit.version-requise"));
    }

    @Test
    void doitRefuserUneEcritureAveugleParEtoile() throws Exception {
        // Arrange
        String catalogue = creerParA();

        // Act
        ResultActions reponse = modifier(sessionA, catalogue, "*", LIBELLES_A);

        // Assert
        reponse.andExpect(status().isPreconditionRequired())
                .andExpect(jsonPath("$.code").value("commun.conflit.version-requise"));
    }

    @Test
    void doitRefuserUneEtiquetteFaible() throws Exception {
        // Arrange
        String catalogue = creerParA();

        // Act
        ResultActions reponse = modifier(sessionA, catalogue, "W/\"0\"", LIBELLES_A);

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].champ").value("If-Match"))
                .andExpect(jsonPath("$.erreurs[0].code").value("commun.validation.format-invalide"));
    }

    @Test
    void doitSignalerIntrouvableUnCatalogueDUnAutreTenantMemeAvecUneVersion() throws Exception {
        // Arrange
        String catalogue = creerParA();

        // Act
        ResultActions reponse = modifier(Jetons.porteur(UUID.randomUUID(), PERMISSIONS_A), catalogue, "\"0\"", LIBELLES_A);

        // Assert
        reponse.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("referentiel.catalogue.introuvable"));
    }

    @Test
    void doitIsolerLaLectureDUnCatalogueDUnAutreTenant() throws Exception {
        // Arrange
        String catalogue = creerParA();

        // Act
        ResultActions reponse = lire(Jetons.porteur(UUID.randomUUID(), "referentiel.lire"), catalogue);

        // Assert
        reponse.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("referentiel.catalogue.introuvable"));
    }

    @Test
    void doitRefuserLaLectureDUnCatalogueSansPermission() throws Exception {
        // Arrange
        String catalogue = creerParA();

        // Act
        ResultActions reponse = lire(Jetons.porteur(locataire, "identite.lire"), catalogue);

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    private String creerParA() throws Exception {
        return idCree(mvc.perform(post(CATALOGUES).header(HttpHeaders.AUTHORIZATION, sessionA)
                .contentType(MediaType.APPLICATION_JSON).content(PREPARATIONS)));
    }

    private ResultActions lire(String session, String catalogue) throws Exception {
        return mvc.perform(get(CATALOGUES + "/" + catalogue).header(HttpHeaders.AUTHORIZATION, session));
    }

    private ResultActions modifier(String session, String catalogue, String siCorrespond, String corps) throws Exception {
        return mvc.perform(put(CATALOGUES + "/" + catalogue).header(HttpHeaders.AUTHORIZATION, session)
                .header(HttpHeaders.IF_MATCH, siCorrespond).contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    /** Les deux sessions partent ensemble de la version 0 : l'une écrit, l'autre est refusée, quel que soit l'ordre. */
    private int modifierAuDepart(CyclicBarrier depart, String session, String catalogue, String corps) {
        try {
            depart.await();
            return modifier(session, catalogue, "\"0\"", corps).andReturn().getResponse().getStatus();
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

    private void nommer(String[] permissions, String nom) {
        proprietaire().sql("UPDATE identite.utilisateur SET nom_affiche = :nom WHERE locataire_id = :locataire AND sujet = :sujet")
                .param("nom", nom).param("locataire", locataire).param("sujet", Jetons.sujet(permissions)).update();
    }
}
