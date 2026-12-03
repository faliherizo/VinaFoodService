package ca.vinaitsolution.vinafoodservice.portabilite.support;

import ca.vinaitsolution.vinafoodservice.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Tenant d'essai préparé par l'API (un catalogue du référentiel dont le code sert de marqueur) et lecture d'une archive ZIP. */
public record TenantExporte(UUID locataire, String catalogue) {

    /** Catalogue créé au code {@code marqueur} (en minuscules) : sa présence dans une archive prouve d'où viennent les lignes. */
    public static TenantExporte preparer(MockMvc mvc, UUID locataire, String marqueur) throws Exception {
        String jeton = Jetons.porteur(locataire, "referentiel.administrer", "referentiel.lire");
        String catalogue = envoyer(mvc, jeton, "/api/v1/referentiels/catalogues", "{\"code\": \"" + marqueur.toLowerCase(java.util.Locale.ROOT)
                + "\", \"libelles\": {\"fr-CA\": \"Catégories de denrées\"}}");
        return new TenantExporte(locataire, catalogue);
    }

    /** Fichiers de l'archive, par nom. */
    public static Map<String, byte[]> fichiers(byte[] zip) throws IOException {
        Map<String, byte[]> fichiers = new LinkedHashMap<>();
        try (ZipInputStream entrees = new ZipInputStream(new ByteArrayInputStream(zip))) {
            for (ZipEntry entree = entrees.getNextEntry(); entree != null; entree = entrees.getNextEntry()) {
                fichiers.put(entree.getName(), entrees.readAllBytes());
            }
        }
        return fichiers;
    }

    private static String envoyer(MockMvc mvc, String jeton, String chemin, String corps) throws Exception {
        String reponse = mvc.perform(post(chemin).header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON).content(corps))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(reponse, "$.id");
    }
}
