package ca.vinaitsolution.vinafoodservice.bdd.etapes;

import ca.vinaitsolution.vinafoodservice.bdd.socle.Api;
import ca.vinaitsolution.vinafoodservice.bdd.socle.ContexteBdd;
import ca.vinaitsolution.vinafoodservice.bdd.socle.JeuDeDonnees;
import ca.vinaitsolution.vinafoodservice.bdd.socle.Monde;
import ca.vinaitsolution.vinafoodservice.bdd.socle.Profils;
import com.jayway.jsonpath.JsonPath;
import io.cucumber.java.fr.Alors;
import io.cucumber.java.fr.Quand;
import tools.jackson.databind.node.ObjectNode;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Gabarit de tenant alimentaire (VF-00b ; ENF-35, EF-61 ; ADR 0106). Jeu : {@code gabarit.json}. */
public class EtapesGabarit {

    private static final JeuDeDonnees JEU = JeuDeDonnees.charger("gabarit");
    private static final String LOCATAIRES = "/api/v1/plateforme/locataires";
    private static final String CATALOGUES = "/api/v1/referentiels/catalogues";
    private static final String LECTRICE = "lectrice des référentiels";
    private final Monde monde;
    private final Api api;
    private final Profils profils;
    private UUID inscrit;

    public EtapesGabarit(Monde monde, Api api, Profils profils) {
        this.monde = monde;
        this.api = api;
        this.profils = profils;
    }

    @Quand("l'opératrice de la plateforme inscrit un donneur d'ordre")
    public void inscrire() {
        api.envoyer(profils.jetonOperatrice(), LOCATAIRES, demande());
        assertThat(monde.derniere().statut()).as(monde.derniere().corps()).isEqualTo(201);
        inscrit = UUID.fromString(JsonPath.read(monde.derniere().corps(), "$.id"));
    }

    @Quand("la gestionnaire de contrats tente d'inscrire un donneur d'ordre")
    public void inscrireSansDroit() {
        api.envoyer(profils.jeton("gestionnaire de contrats"), LOCATAIRES, demande());
    }

    @Alors("le nouveau tenant compte autant de catalogues que le gabarit a de types")
    public void autantDeCatalogues() {
        api.lire(profils.jetonAilleurs(LECTRICE, inscrit), CATALOGUES);
        assertThat(monde.derniere().statut()).as(monde.derniere().corps()).isEqualTo(200);
        assertThat(JsonPath.<List<String>>read(monde.derniere().corps(), "$[*].code")).hasSize(JEU.noeud("/nombreDeTypes").asInt());
    }

    @Alors("son catalogue {texte} propose ses valeurs initiales dans l'ordre du gabarit")
    public void valeursInitiales(String catalogue) {
        api.lire(profils.jetonAilleurs(LECTRICE, inscrit), CATALOGUES + "/" + identifiant(catalogue) + "/valeurs");
        List<String> attendues = new ArrayList<>();
        JEU.noeud("/catalogues/" + catalogue).forEach(code -> attendues.add(code.asString()));
        assertThat(JsonPath.<List<String>>read(monde.derniere().corps(), "$.elements[*].code")).containsExactlyElementsOf(attendues);
    }

    @Quand("le tenant de référence cherche le catalogue {texte} du nouveau tenant")
    public void depuisLeTenantDeReference(String catalogue) {
        api.lire(profils.jeton(LECTRICE), CATALOGUES + "/" + identifiant(catalogue));
    }

    @Alors("aucun tenant n'a été inscrit sous ce nom")
    public void aucunTenant() {
        assertThat(ContexteBdd.base().sql("SELECT count(*) FROM locataire.locataire WHERE code = :code").param("code", code())
                .query(Long.class).single()).isZero();
    }

    private String identifiant(String catalogue) {
        api.lire(profils.jetonAilleurs(LECTRICE, inscrit), CATALOGUES);
        List<String> ids = JsonPath.read(monde.derniere().corps(), "$[?(@.code == '" + catalogue + "')].id");
        assertThat(ids).as(catalogue).hasSize(1);
        return ids.getFirst();
    }

    private String demande() {
        ObjectNode demande = ((ObjectNode) JEU.noeud("/inscription")).deepCopy();
        demande.put("code", code());
        return demande.toString();
    }

    /** Code d'inscription propre au scénario (le registre est partagé entre scénarios). */
    private String code() {
        return "bdd-" + monde.locataire().toString().substring(0, 8);
    }
}
