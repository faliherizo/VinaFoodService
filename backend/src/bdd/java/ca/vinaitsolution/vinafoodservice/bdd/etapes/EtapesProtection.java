package ca.vinaitsolution.vinafoodservice.bdd.etapes;

import ca.vinaitsolution.vinafoodservice.bdd.socle.ContexteBdd;
import ca.vinaitsolution.vinafoodservice.bdd.socle.JeuDeDonnees;
import ca.vinaitsolution.vinafoodservice.bdd.socle.Monde;
import io.cucumber.java.fr.Alors;
import io.cucumber.java.fr.Et;
import org.springframework.beans.factory.annotation.Qualifier;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/** Protections constatées à l'exécution (ENF-25, ENF-27, ENF-28, ENF-29) : en-têtes, secrets au repos, journal altéré, accès anormal. */
public class EtapesProtection {

    private final Monde monde;
    private final ExecutorService detection;

    public EtapesProtection(Monde monde, @Qualifier("executeurDetection") ExecutorService detection) {
        this.monde = monde;
        this.detection = detection;
    }

    @Alors("la réponse porte chaque en-tête de protection du jeu {texte}")
    public void laReponsePorteLesEntetes(String jeu) {
        JeuDeDonnees.charger(jeu).noeud("/entetes").properties().forEach(entete ->
                assertThat(monde.entete(entete.getKey())).as(entete.getKey()).contains(entete.getValue().asString()));
    }

    /** Toutes les colonnes de tous les modules, en texte, hors RLS : le secret n'est nulle part en clair, son empreinte seule est gardée. */
    @Alors("la valeur retenue sous {texte} ne figure dans aucune table de la base")
    public void leSecretNEstPasEnClair(String nom) {
        String secret = monde.identifiant(nom);
        List<String> tables = ContexteBdd.base().sql("SELECT quote_ident(table_schema) || '.' || quote_ident(table_name) FROM information_schema.tables "
                + "WHERE table_type = 'BASE TABLE' AND table_schema NOT IN ('pg_catalog', 'information_schema')").query(String.class).list();
        assertThat(secret).hasSizeGreaterThan(20);
        assertThat(tables).hasSizeGreaterThan(150).allSatisfy(table -> assertThat(ContexteBdd.base()
                .sql("SELECT count(*) FROM " + table + " ligne WHERE strpos(ligne::text, :secret) > 0").param("secret", secret).query(Long.class).single())
                .as(table).isZero());
    }

    /** Ce qu'aucune permission de l'application ne permet : une main qui a la base réécrit l'auteur d'une entrée. */
    @Et("l'auteur de la première entrée du journal est réécrit directement dans la base")
    public void altererLeJournal() {
        assertThat(ContexteBdd.base().sql("UPDATE audit.entree_journal_configuration SET acteur = 'quelqu-un' WHERE locataire_id = :t AND rang = 1")
                .param("t", monde.locataire()).update()).isEqualTo(1);
    }

    /**
     * La détection suit chaque consignation hors de la requête, sur un exécuteur à un seul fil (ADR 0196) : une tâche vide confiée
     * après les activités n'est exécutée qu'une fois leurs détections terminées. Rien n'est appelé à la place de la vraie source.
     */
    @Et("la détection a examiné les activités consignées")
    public void laDetectionAExamine() throws Exception {
        detection.submit(() -> { }).get(10, TimeUnit.SECONDS);
    }
}
