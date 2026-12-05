package ca.vinaitsolution.vinafoodservice.bdd.socle;

import io.cucumber.spring.ScenarioScope;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

/** Appels de l'API réelle (chaîne de sécurité comprise) au nom d'un profil ; la réponse est retenue par le monde du scénario. */
@ScenarioScope
public class Api {

    private final MockMvc mvc;
    private final Monde monde;

    public Api(MockMvc mvc, Monde monde) {
        this.mvc = mvc;
        this.monde = monde;
    }

    public Monde.Reponse lire(String jeton, String chemin) {
        return executer(get(monde.remplir(chemin)), jeton);
    }

    public Monde.Reponse envoyer(String jeton, String chemin, String corpsJson) {
        return executer(post(monde.remplir(chemin)).contentType(MediaType.APPLICATION_JSON).content(monde.remplir(corpsJson)), jeton);
    }

    /**
     * Requête quelconque : méthode, chemin et corps (gabarits remplis), en-têtes ajoutés tels quels ({@code If-Match}…). Le corps est
     * du JSON, sauf si les en-têtes nomment un autre {@code Content-Type}.
     */
    public Monde.Reponse executer(String jeton, Requete requete) {
        MockHttpServletRequestBuilder construite = request(org.springframework.http.HttpMethod.valueOf(requete.methode()),
                monde.remplir(requete.chemin()));
        requete.entetes().forEach((nom, valeur) -> {
            if (!HttpHeaders.CONTENT_TYPE.equalsIgnoreCase(nom)) {
                construite.header(nom, monde.remplir(valeur));
            }
        });
        String type = requete.entetes().getOrDefault(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE);
        if (requete.binaire().length > 0) {
            construite.contentType(type).content(requete.binaire());
        } else if (!requete.corps().isEmpty()) {
            construite.contentType(type).content(monde.remplir(requete.corps()));
        }
        return executer(construite, jeton);
    }

    private Monde.Reponse executer(MockHttpServletRequestBuilder requete, String jeton) {
        try {
            var resultat = mvc.perform(jeton.isEmpty() ? requete : requete.header(HttpHeaders.AUTHORIZATION, jeton)).andReturn().getResponse();
            Map<String, String> entetes = new HashMap<>();
            resultat.getHeaderNames().forEach(nom -> entetes.put(nom.toLowerCase(Locale.ROOT), resultat.getHeader(nom)));
            monde.entetes(entetes);
            Monde.Reponse reponse = new Monde.Reponse(resultat.getStatus(), resultat.getContentAsString(StandardCharsets.UTF_8),
                    String.valueOf(resultat.getContentType()), String.valueOf(resultat.getHeader(HttpHeaders.CONTENT_DISPOSITION)));
            monde.repondu(reponse);
            return reponse;
        } catch (Exception erreur) {
            throw new IllegalStateException("Requête impossible : " + erreur.getMessage(), erreur);
        }
    }

    /**
     * Requête décrite par un jeu de données : méthode HTTP, chemin, corps JSON (vide : aucun), en-têtes, et corps binaire (une
     * photographie, VF-04b) qui, s'il est présent, remplace le corps texte.
     */
    public record Requete(String methode, String chemin, String corps, Map<String, String> entetes, byte[] binaire) {

        public Requete(String methode, String chemin, String corps, Map<String, String> entetes) {
            this(methode, chemin, corps, entetes, new byte[0]);
        }
    }
}
