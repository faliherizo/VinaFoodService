package ca.vinaitsolution.vinafoodservice.integration.infrastructure.fournisseur.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.integration.application.port.ConnecteurFournisseur;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ListePrixTireeVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.PrixTireVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.Connecteur;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.EnvoiBon;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CodeProtocole;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.stream.StreamSupport;

/**
 * Doublure de démonstration (protocole {@value #CODE}, ADR 0157) : aucun appel réseau. Le tirage rend la liste de prix FICTIVE de la
 * ressource {@code integration/demonstration-prix.json} (en vigueur dans N jours) ; l'envoi d'un bon et l'essai réussissent toujours.
 * Elle montre les échanges sans fournisseur réel et sert de second sujet aux suites de contrat du port.
 */
public class ConnecteurFictifAdaptateur implements ConnecteurFournisseur {

    public static final String CODE = "demonstration";
    static final String RESSOURCE = "integration/demonstration-prix.json";

    private final JsonNode liste;
    private final Horloge horloge;

    public ConnecteurFictifAdaptateur(JsonMapper json, Horloge horloge) {
        this.horloge = horloge;
        // Jackson ferme le flux qu'il a lu (AUTO_CLOSE_SOURCE, par défaut).
        this.liste = json.readTree(ConnecteurFictifAdaptateur.class.getClassLoader().getResourceAsStream(RESSOURCE));
    }

    @Override
    public CodeProtocole protocole() {
        return new CodeProtocole(CODE);
    }

    @Override
    public boolean exigeAdresse() {
        return false;
    }

    @Override
    public ListePrixTireeVue tirerPrix(Connecteur connecteur) {
        long jours = Long.parseLong(liste.path("enVigueurLe").asString().replace("+", ""));
        List<PrixTireVue> prix = StreamSupport.stream(liste.path("prix").spliterator(), false)
                .map(ligne -> new PrixTireVue(ligne.path("codeProduit").asString(), ligne.path("prix").asString())).toList();
        return new ListePrixTireeVue(horloge.aujourdhui().plusDays(jours), prix);
    }

    @Override
    public void envoyerBon(Connecteur connecteur, EnvoiBon envoi) {
        // La doublure accuse réception de tout bon : rien ne sort de la plateforme.
    }

    @Override
    public void tester(Connecteur connecteur) {
        // La doublure est toujours joignable.
    }
}
