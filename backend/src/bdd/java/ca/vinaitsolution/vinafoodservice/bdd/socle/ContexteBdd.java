package ca.vinaitsolution.vinafoodservice.bdd.socle;

import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import io.cucumber.spring.CucumberContextConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * Contexte Spring des scénarios : celui des tests d'intégration (PostgreSQL 17 réel, rôle applicatif soumis à la RLS, API complète),
 * les scénarios passent par l'API comme un client réel. L'état de scénario est importé ici, jamais détecté par balayage : les
 * classes BDD vivent dans le chemin de classes des tests d'intégration, dont le contexte ne connaît pas la portée de scénario.
 */
@CucumberContextConfiguration
@Import({Monde.class, Api.class, Profils.class, AnnuaireDeLOrganisme.class})
public class ContexteBdd extends IntegrationPostgres {

    /** Connexion du propriétaire, hors RLS : préparer ou retrouver ce que l'API ne publie pas (nom affiché d'un utilisateur inscrit). */
    public static JdbcClient base() {
        return proprietaire();
    }
}
