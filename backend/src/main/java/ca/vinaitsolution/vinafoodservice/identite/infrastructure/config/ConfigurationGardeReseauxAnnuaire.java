package ca.vinaitsolution.vinafoodservice.identite.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.PlageReseau;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

/**
 * Garde-fou de démarrage des réseaux d'annuaire (VM-06b, ADR 0058). La liste des réseaux où un annuaire LDAPS peut se trouver est la
 * parade à la falsification de requête côté serveur (SSRF, ADR 0045) : elle ne vaut rien si elle couvre la plateforme elle-même. Hors
 * des profils {@code local} et {@code test}, un réseau permis ne recouvre ni la boucle locale, ni le service de métadonnées de
 * l'hébergeur (lien local IPv4, IMDS IPv6), ni le réseau privé de la plateforme ({@value #PLATEFORME}, posé par Terraform : le VPC),
 * qui doit alors être déclaré.
 */
@Configuration
public class ConfigurationGardeReseauxAnnuaire {

    static final String PERMIS = "vinafood.annuaire.reseaux-permis";
    static final String PLATEFORME = "vinafood.annuaire.reseau-plateforme";
    private static final List<PlageReseau> TOUJOURS_INTERDITS = Stream.of("127.0.0.0/8", "::1/128", "169.254.0.0/16", "fd00:ec2::/32")
            .map(PlageReseau::lire).toList();

    /** Vérifié à la création d'un post-traiteur d'usine : avant tout bean ordinaire, donc avant toute liaison à un annuaire. */
    @Bean
    static BeanFactoryPostProcessor gardeReseauxAnnuaire(Environment environnement) {
        verifier(environnement);
        return usine -> { };
    }

    static void verifier(Environment environnement) {
        if (environnement.matchesProfiles("local", "test")) {
            return;
        }
        List<PlageReseau> permis = Arrays.stream(environnement.getProperty(PERMIS, "").split(",", -1)).map(String::strip)
                .filter(reseau -> !reseau.isEmpty()).map(PlageReseau::lire).toList();
        if (permis.isEmpty()) {
            return;
        }
        String plateforme = environnement.getProperty(PLATEFORME, "");
        if (plateforme.isBlank()) {
            throw new IllegalStateException(PLATEFORME + " absent : le réseau privé de la plateforme doit être déclaré pour être exclu");
        }
        List<PlageReseau> interdits = Stream.concat(TOUJOURS_INTERDITS.stream(), Stream.of(PlageReseau.lire(plateforme))).toList();
        permis.stream().filter(reseau -> interdits.stream().anyMatch(reseau::chevauche)).findFirst().ifPresent(reseau -> {
            throw new IllegalStateException("Réseau d'annuaire " + reseau.texte() + " refusé : il recouvre la boucle locale, les "
                    + "métadonnées de l'hébergeur ou le réseau de la plateforme (SSRF)");
        });
    }
}
