package ca.vinaitsolution.vinafoodservice.inventaire.api;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.EnregistrerMouvementCommande;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.gestionnaire.EnregistrerMouvementGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.MouvementId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.NatureMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.OrigineMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.QuantiteSaisie;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.TypeOrigine;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.UniteId;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tenant d'essai de l'inventaire monté par l'API : unités (kg, sac de 20 kg), une catégorie, la farine, un motif « Bris », une
 * périodicité hebdomadaire, un site ; puis une entrée de 25 kg à 1,80 $ par le point d'entrée applicatif des autres modules.
 */
final class ScenarioInventaire {

    static final String INVENTAIRE = "/api/v1/inventaire";
    private static final String CATALOGUES = "/api/v1/referentiels/catalogues";

    final UUID locataire = UUID.randomUUID();
    final String jeton = Jetons.porteur(locataire, "inventaire.lire", "inventaire.ecrire", "inventaire.configurer", "catalogue.lire",
            "catalogue.ecrire", "referentiel.lire", "referentiel.administrer", "organisation.lire", "organisation.administrer");
    private final MockMvc mvc;
    private final EnregistrerMouvementGestionnaire entrees;
    String kg;
    String sac;
    String farine;
    String bris;
    String hebdomadaire;
    String periodicites;
    String site;

    ScenarioInventaire(MockMvc mvc, EnregistrerMouvementGestionnaire entrees) {
        this.mvc = mvc;
        this.entrees = entrees;
    }

    ScenarioInventaire monter(Instant le) throws Exception {
        String unites = catalogue("unites");
        kg = valeur(unites, "KG");
        sac = valeur(unites, "SAC");
        designer("catalogue.unites", unites);
        String categories = catalogue("categories");
        String epicerie = valeur(categories, "EPICERIE");
        designer("catalogue.categories", categories);
        String motifs = catalogue("motifs");
        bris = valeur(motifs, "BRIS");
        designer("inventaire.motifs-ajustement", motifs);
        periodicites = catalogue("periodicites");
        hebdomadaire = valeur(periodicites, "HEBDOMADAIRE");
        designer("inventaire.periodicites", periodicites);
        farine = idCree(envoyer(post("/api/v1/catalogue/denrees"), jeton, "{\"code\": \"EPI-0003\", \"nom\": \"Farine tout usage\", "
                + "\"categorieId\": \"" + epicerie + "\", \"unitePrincipaleId\": \"" + kg + "\"}"));
        envoyer(put("/api/v1/catalogue/denrees/" + farine + "/conversions").header(HttpHeaders.IF_MATCH, "\"0\""), jeton,
                "{\"conversions\": [{\"uniteId\": \"" + sac + "\", \"facteur\": 20}]}").andExpect(status().isNoContent());
        site = idCree(envoyer(post("/api/v1/installations"), jeton, "{\"code\": \"CAMP\", \"nom\": \"Camp nord\"}"));
        entree(farine, "25", "1.80", le);
        return this;
    }

    /** Une livraison reçue : son origine, la denrée, la quantité en kg et le coût du kg. */
    record Livraison(OrigineMouvement origine, String denree, String quantite, String cout) {
    }

    Optional<MouvementId> entree(String denree, String quantite, String cout, Instant le) {
        return entree(new Livraison(new OrigineMouvement(TypeOrigine.RECEPTION, UUID.randomUUID()), denree, quantite, cout), le);
    }

    Optional<MouvementId> entree(Livraison livraison, Instant le) {
        OrigineMouvement origine = livraison.origine();
        String denree = livraison.denree();
        String quantite = livraison.quantite();
        String cout = livraison.cout();
        return entrees.traiter(new EnregistrerMouvementCommande(new LocataireId(locataire), new SiteId(UUID.fromString(site)),
                new EnregistrerMouvementCommande.Mouvement(new DenreeId(UUID.fromString(denree)), NatureMouvement.ENTREE,
                        new QuantiteSaisie(Optional.of(new BigDecimal(quantite)), Optional.of(new UniteId(UUID.fromString(kg)))),
                        Optional.of(new BigDecimal(cout))),
                new EnregistrerMouvementCommande.Provenance(origine, new Acteur("reception-demo"), le)));
    }

    ResultActions envoyer(MockHttpServletRequestBuilder requete) throws Exception {
        return mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, jeton));
    }

    ResultActions envoyer(MockHttpServletRequestBuilder requete, String corps) throws Exception {
        return envoyer(requete, jeton, corps);
    }

    ResultActions envoyer(MockHttpServletRequestBuilder requete, String porteur, String corps) throws Exception {
        return mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, porteur).contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    static String idCree(ResultActions reponse) throws Exception {
        return JsonPath.read(reponse.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");
    }

    private void designer(String role, String catalogue) throws Exception {
        envoyer(post("/api/v1/referentiels/designations"), "{\"role\": \"" + role + "\", \"catalogueId\": \"" + catalogue + "\"}")
                .andExpect(status().isNoContent());
    }

    private String catalogue(String code) throws Exception {
        return idCree(envoyer(post(CATALOGUES), "{\"code\": \"" + code + "\", \"libelles\": {\"fr-CA\": \"" + code + "\"}}"));
    }

    private String valeur(String catalogue, String code) throws Exception {
        return valeur(catalogue, code, "2026-01-01");
    }

    /** Valeur d'un catalogue qui prend effet au jour donné : à venir, elle n'est pas encore en vigueur. */
    String valeur(String catalogue, String code, String effetDu) throws Exception {
        return idCree(envoyer(post(CATALOGUES + "/" + catalogue + "/valeurs"), "{\"code\": \"" + code
                + "\", \"libelles\": {\"fr-CA\": \"" + code + "\"}, \"effetDu\": \"" + effetDu + "\"}"));
    }
}
