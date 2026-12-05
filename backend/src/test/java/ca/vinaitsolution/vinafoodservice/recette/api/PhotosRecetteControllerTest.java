package ca.vinaitsolution.vinafoodservice.recette.api;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.evenement.LocataireEfface;
import ca.vinaitsolution.vinafoodservice.recette.domaine.port.RecetteRepository;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.recette.doublure.ImagesEssai;
import ca.vinaitsolution.vinafoodservice.recette.doublure.RecetteFabrique;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import com.jayway.jsonpath.JsonPath;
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

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Photographies d'une recette de bout en bout sur PostgreSQL réel (VF-04b, EF-07, ADR 0117) : contrat, admission, accès. */
class PhotosRecetteControllerTest extends IntegrationPostgres {

    private static final String RECETTES = "/api/v1/recette/recettes/";
    private static final MediaType JPEG = MediaType.IMAGE_JPEG;

    @Autowired
    private RecetteRepository recettes;

    @Autowired
    private ApplicationEventPublisher evenements;

    private final UUID locataire = UUID.randomUUID();
    private final String chef = Jetons.porteur(locataire, "recette.lire", "recette.ecrire");
    private String photos;

    @BeforeEach
    void preparerUneRecette() {
        RecetteId recette = new RecetteId(UUID.randomUUID());
        recettes.ajouter(RecetteFabrique.nouvelle(new LocataireId(locataire), recette, "Pâté chinois"));
        photos = RECETTES + recette.valeur() + "/photos";
    }

    @Test
    void doitAjouterPuisServirLaPhotographieReencodee() throws Exception {
        // Arrange
        byte[] depose = ImagesEssai.jpegOriente(3000, 1500, 6, false);

        // Act
        ResultActions reponse = deposer(photos + "?texteRemplacement=Assiette dressée", JPEG, depose, chef);

        // Assert
        String id = JsonPath.read(reponse.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");
        reponse.andExpect(header().string(HttpHeaders.LOCATION, photos + "/" + id))
                .andExpect(jsonPath("$.rang").value(1))
                .andExpect(jsonPath("$.texteRemplacement").value("Assiette dressée"))
                .andExpect(jsonPath("$.typeMedia").value("image/jpeg"))
                .andExpect(jsonPath("$.largeur").value(1024))
                .andExpect(jsonPath("$.hauteur").value(2048))
                .andExpect(jsonPath("$.version").value(0));
        envoyer(get(photos), chef).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(id));
        byte[] servi = envoyer(get(photos + "/" + id + "/contenu"), chef).andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, "image/jpeg"))
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "max-age=86400, private"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, "inline"))
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(Arrays.copyOf(servi, 2)).containsExactly(0xFF, 0xD8);
        assertThat(new String(servi, StandardCharsets.ISO_8859_1)).doesNotContain("Exif").doesNotContain(ImagesEssai.SECRET);
    }

    @Test
    void doitSeFierAuxOctetsPlutotQuAuTypeDeclare() throws Exception {
        // Act
        ResultActions reponse = deposer(photos + "?texteRemplacement=Portion", JPEG, ImagesEssai.png(10, 10), chef);

        // Assert
        reponse.andExpect(status().isCreated()).andExpect(jsonPath("$.typeMedia").value("image/png"));
    }

    @Test
    void doitRefuserUnDepotSansTexteNiImage() throws Exception {
        // Act
        ResultActions reponse = deposer(photos, JPEG, "<svg/>".getBytes(StandardCharsets.UTF_8), chef);

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[*].champ", contains("texteRemplacement", "photo")))
                .andExpect(jsonPath("$.erreurs[1].code").value("recette.photo.format-invalide"));
    }

    @Test
    void doitRefuserUnFichierTropLourdSansLeLireEnEntier() throws Exception {
        // Arrange
        byte[] lourd = Arrays.copyOf(ImagesEssai.jpeg(8, 8), 6 * 1024 * 1024);

        // Act
        ResultActions reponse = deposer(photos + "?texteRemplacement=Lourd", JPEG, lourd, chef);

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].code").value("recette.photo.taille-invalide"));
    }

    @Test
    void doitRefuserUnTypeDeContenuQuiNEstPasUneImageAdmise() throws Exception {
        // Act
        ResultActions reponse = deposer(photos + "?texteRemplacement=Anime", MediaType.IMAGE_GIF, new byte[]{'G', 'I', 'F'}, chef);

        // Assert
        reponse.andExpect(status().isUnsupportedMediaType());
    }

    @Test
    void doitRefuserUneImageIllisible() throws Exception {
        // Act
        ResultActions reponse = deposer(photos + "?texteRemplacement=Tronquee", JPEG, Arrays.copyOf(ImagesEssai.jpeg(64, 64), 30), chef);

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].code").value("recette.photo.illisible"));
    }

    @Test
    void doitRefuserUneImageAuxDimensionsDemesureesSansLaDecoder() throws Exception {
        // Act
        ResultActions reponse = deposer(photos + "?texteRemplacement=Immense", JPEG, ImagesEssai.pngAnnonce(20_000, 20_000), chef);

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].code").value("recette.photo.dimensions-invalides"));
    }

    @Test
    void doitRefuserUneOnziemePhotographie() throws Exception {
        // Arrange
        ajouterDix();

        // Act
        ResultActions reponse = deposer(photos + "?texteRemplacement=De trop", JPEG, ImagesEssai.jpeg(8, 8), chef);

        // Assert
        reponse.andExpect(status().isUnprocessableContent()).andExpect(jsonPath("$.code").value("recette.photo.plafond-atteint"));
    }

    @Test
    void doitModifierLeTexteSurLaVersionLueEtExigerCetteVersion() throws Exception {
        // Arrange
        String photo = photos + "/" + ajoutee("Avant");
        String corps = "{\"texteRemplacement\": \"Après\"}";

        // Act
        ResultActions reponse = envoyer(put(photo).header(HttpHeaders.IF_MATCH, "\"0\""), chef, corps);

        // Assert
        reponse.andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"1\""));
        envoyer(get(photos), chef).andExpect(jsonPath("$[0].texteRemplacement").value("Après"));
        envoyer(put(photo).header(HttpHeaders.IF_MATCH, "\"0\""), chef, corps).andExpect(status().isConflict());
        envoyer(put(photo), chef, corps).andExpect(status().isPreconditionRequired());
        envoyer(put(photo).header(HttpHeaders.IF_MATCH, "\"1\""), chef, "{}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].champ").value("texteRemplacement"));
    }

    @Test
    void doitRetirerLaPhotographieEtSonContenu() throws Exception {
        // Arrange
        String photo = photos + "/" + ajoutee("Assiette");

        // Act
        ResultActions reponse = envoyer(delete(photo), chef);

        // Assert
        reponse.andExpect(status().isNoContent());
        envoyer(get(photo + "/contenu"), chef).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("recette.photo.introuvable"));
        envoyer(delete(photo), chef).andExpect(status().isNotFound());
        envoyer(get(photos), chef).andExpect(jsonPath("$", hasSize(0)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"lister", "contenu", "retirer", "ajouter", "modifier"})
    void doitRendreIntrouvablesLaRecetteEtLaPhotographieDUnAutreTenant(String operation) throws Exception {
        // Arrange
        String photo = photos + "/" + ajoutee("Assiette");
        String voisin = Jetons.porteur(UUID.randomUUID(), "recette.lire", "recette.ecrire");

        // Act
        ResultActions reponse = operer(operation, photo, voisin);

        // Assert
        reponse.andExpect(status().isNotFound());
        envoyer(get(photo + "/contenu"), chef).andExpect(status().isOk());
    }

    @ParameterizedTest
    @ValueSource(strings = {"ajouter", "modifier", "retirer"})
    void doitReserverLEditionALaPermissionDEcriture(String operation) throws Exception {
        // Arrange
        String photo = photos + "/" + ajoutee("Assiette");

        // Act
        ResultActions reponse = operer(operation, photo, Jetons.porteur(locataire, "recette.lire"));

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @ParameterizedTest
    @ValueSource(strings = {"lister", "contenu"})
    void doitReserverLaLectureALaPermissionDeLecture(String operation) throws Exception {
        // Arrange
        String photo = photos + "/" + ajoutee("Assiette");

        // Act
        ResultActions reponse = operer(operation, photo, Jetons.porteur(locataire, "menu.lire"));

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    private void ajouterDix() throws Exception {
        for (int rang = 1; rang <= 10; rang++) {
            deposer(photos + "?texteRemplacement=Photo " + rang, JPEG, ImagesEssai.jpeg(8, 8), chef).andExpect(status().isCreated());
        }
    }

    private ResultActions operer(String operation, String photo, String jeton) throws Exception {
        return switch (operation) {
            case "lister" -> envoyer(get(photos), jeton);
            case "contenu" -> envoyer(get(photo + "/contenu"), jeton);
            case "retirer" -> envoyer(delete(photo), jeton);
            case "modifier" -> envoyer(put(photo).header(HttpHeaders.IF_MATCH, "\"0\""), jeton, "{\"texteRemplacement\": \"x\"}");
            default -> deposer(photos + "?texteRemplacement=Autre", JPEG, ImagesEssai.jpeg(8, 8), jeton);
        };
    }

    @Test
    void doitPurgerLesBinairesALaDestructionDuTenant() throws Exception {
        // Arrange
        String photo = photos + "/" + ajoutee("Assiette");

        // Act
        evenements.publishEvent(new LocataireEfface(new LocataireId(locataire)));

        // Assert
        envoyer(get(photo + "/contenu"), chef).andExpect(status().isNotFound());
    }

    private String ajoutee(String texte) throws Exception {
        return JsonPath.read(deposer(photos + "?texteRemplacement=" + texte, JPEG, ImagesEssai.jpeg(16, 16), chef)
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");
    }

    private ResultActions deposer(String chemin, MediaType type, byte[] octets, String jeton) throws Exception {
        return mvc.perform(post(chemin).header(HttpHeaders.AUTHORIZATION, jeton).contentType(type).content(octets));
    }

    private ResultActions envoyer(MockHttpServletRequestBuilder requete, String jeton) throws Exception {
        return mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, jeton));
    }

    private ResultActions envoyer(MockHttpServletRequestBuilder requete, String jeton, String corps) throws Exception {
        return mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON).content(corps));
    }
}
