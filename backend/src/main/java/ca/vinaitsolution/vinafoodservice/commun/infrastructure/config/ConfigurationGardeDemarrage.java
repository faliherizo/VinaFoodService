package ca.vinaitsolution.vinafoodservice.commun.infrastructure.config;

import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

import java.util.Arrays;
import java.util.Set;

/**
 * Garde-fou de démarrage (VM-02b, ADR 0044), évalué à la création d'un post-traiteur d'usine, donc avant tout bean ordinaire et avant
 * toute migration Liquibase. Hors des profils {@code local} et {@code perf}, seuls les contextes de la liste blanche sont admis : le
 * contexte {@code demo} charge des comptes et un mot de passe de démonstration publics, un contexte vide vaut « tous » pour Liquibase,
 * et une expression ({@code !}, {@code or}, {@code and}, parenthèses) pourrait les sélectionner sans les nommer.
 * <p>VM-06b (ADR 0058) : hors des profils {@code local} et {@code test}, les mandataires dont Tomcat croit {@code X-Forwarded-For}
 * doivent être déclarés ({@value #MANDATAIRES}, posé par Terraform : sous-réseaux du répartiteur et du client Web). La valeur par
 * défaut (boucle locale et réseau des conteneurs) ferait croire l'adresse source déclarée par n'importe quel conteneur ou poste du
 * réseau privé — et, par elle, une plage interne qui dispense du second facteur (ADR 0045).
 */
@Configuration
public class ConfigurationGardeDemarrage {

    static final String CONTEXTES = "spring.liquibase.contexts";
    static final String MANDATAIRES = "VINAFOOD_MANDATAIRES_INTERNES";
    private static final Set<String> CONTEXTES_ADMIS = Set.of("production", "test");

    @Bean
    static BeanFactoryPostProcessor gardeDonneesDemonstration(Environment environnement) {
        verifier(environnement);
        return usine -> { };
    }

    @Bean
    static BeanFactoryPostProcessor gardeMandatairesInternes(Environment environnement) {
        verifierMandataires(environnement);
        return usine -> { };
    }

    static void verifierMandataires(Environment environnement) {
        if (environnement.matchesProfiles("local", "test")) {
            return;
        }
        if (environnement.getProperty(MANDATAIRES, "").isBlank()) {
            throw new IllegalStateException(MANDATAIRES + " absent hors des profils local et test : déclarez les seuls mandataires "
                    + "dont X-Forwarded-For est cru (sous-réseaux du répartiteur et du client Web)");
        }
    }

    static void verifier(Environment environnement) {
        if (environnement.matchesProfiles("local", "perf")) {
            return;
        }
        String contextes = environnement.getProperty(CONTEXTES, "");
        boolean estAdmis = !contextes.isBlank() && Arrays.stream(contextes.split(",", -1)).map(String::strip)
                .allMatch(CONTEXTES_ADMIS::contains);
        if (!estAdmis) {
            throw new IllegalStateException("Contexte Liquibase « " + contextes + " » refusé hors des profils local et perf : seuls "
                    + String.join(", ", CONTEXTES_ADMIS.stream().sorted().toList()) + " sont admis");
        }
    }
}
