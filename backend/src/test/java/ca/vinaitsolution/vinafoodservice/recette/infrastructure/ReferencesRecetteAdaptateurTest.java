package ca.vinaitsolution.vinafoodservice.recette.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.recette.application.port.ReferencesRecette;
import ca.vinaitsolution.vinafoodservice.recette.application.port.ReferencesRecette.Usage;
import ca.vinaitsolution.vinafoodservice.recette.doublure.ReferencesRecetteContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Contrat de la couche anticorruption des référentiels contre les modules réels (PostgreSQL) : catalogues créés et désignés par
 * l'API du référentiel, comme le fait l'administration du tenant.
 */
class ReferencesRecetteAdaptateurTest extends IntegrationPostgres implements ReferencesRecetteContrat {

    private static final String CATALOGUES = "/api/v1/referentiels/catalogues";
    private static final Map<Usage, String> ROLES = Map.of(Usage.TYPES_PLAT, "recette.types-plat", Usage.MODES_CUISSON,
            "recette.modes-cuisson", Usage.USTENSILES, "recette.ustensiles", Usage.UNITES, "catalogue.unites", Usage.ALLERGENES,
            "catalogue.allergenes", Usage.CATEGORIES, "catalogue.categories");

    private final UUID locataire = UUID.randomUUID();
    private final String administratrice = Jetons.porteur(locataire, "referentiel.lire", "referentiel.administrer");

    @Autowired
    private ReferencesRecette references;

    @BeforeEach
    void inscrire() {
        Jetons.inscrire(locataire);
    }

    @Override
    public ReferencesRecette references() {
        return references;
    }

    @Override
    public LocataireId locataire() {
        return new LocataireId(locataire);
    }

    @Override
    public UUID designer(Usage usage, String code) throws Exception {
        String catalogue = creer(CATALOGUES, "{\"code\": \"c-" + usage.name().replace('_', '-').toLowerCase(Locale.ROOT) + "\", \"libelles\": {\"fr-CA\": \"" + code + "\"}}");
        String valeur = creer(CATALOGUES + "/" + catalogue + "/valeurs", "{\"code\": \"" + code + "\", \"libelles\": {\"fr-CA\": \"" + code
                + "\"}, \"effetDu\": \"2026-01-01\"}");
        mvc.perform(post("/api/v1/referentiels/designations").header(HttpHeaders.AUTHORIZATION, administratrice)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"role\": \"" + ROLES.get(usage) + "\", \"catalogueId\": \"" + catalogue + "\"}"))
                .andExpect(status().isNoContent());
        return UUID.fromString(valeur);
    }

    private String creer(String chemin, String corps) throws Exception {
        return JsonPath.read(mvc.perform(post(chemin).header(HttpHeaders.AUTHORIZATION, administratrice).contentType(MediaType.APPLICATION_JSON)
                .content(corps)).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");
    }
}
