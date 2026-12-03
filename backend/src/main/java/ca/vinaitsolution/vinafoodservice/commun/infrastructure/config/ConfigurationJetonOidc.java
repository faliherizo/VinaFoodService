package ca.vinaitsolution.vinafoodservice.commun.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.application.port.FournisseursIdentite;
import ca.vinaitsolution.vinafoodservice.commun.application.port.RattachementIdentite;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.proprietes.ProprietesEmetteurPlateforme;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite.AccesReseauFournisseur;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite.ChaineDecodage;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite.DecodeurFournisseurs;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite.DecodeurSujet;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite.ValidateurAudience;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite.ValidateurExpiration;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite.ValidateurLocataire;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite.ValidateurPorteePlateforme;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite.ValidateurSujet;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

/**
 * Jetons hors développement (MT-12 a, ADR 0036) : ceux du fournisseur de chaque tenant, inscrit par l'éditeur au registre, et ceux de
 * l'émetteur de l'éditeur, qui n'ouvrent que la console plateforme ; s'y ajoutent les sessions par compte local (ADR 0039). Signature,
 * émetteur, audience et expiration toujours contrôlées.
 */
@Configuration
@Profile("!local & !test")
public class ConfigurationJetonOidc {

    @Bean
    JwtDecoder decodeurJeton(ProprietesEmetteurPlateforme plateforme, FournisseursIdentite fournisseurs, RattachementIdentite rattachement,
                             ChaineDecodage chaine) {
        return chaine.completer(new DecodeurFournisseurs(fournisseurs, rattachement, new AccesReseauFournisseur(false),
                editeur(plateforme)));
    }

    private static JwtDecoder editeur(ProprietesEmetteurPlateforme plateforme) {
        NimbusJwtDecoder decodeur = NimbusJwtDecoder.withJwkSetUri(plateforme.clesPubliques()).build();
        decodeur.setJwtValidator(new DelegatingOAuth2TokenValidator<>(JwtValidators.createDefaultWithIssuer(plateforme.emetteur()),
                new ValidateurExpiration(), ValidateurAudience.obligatoire(plateforme.audience()),
                new ValidateurSujet(plateforme.revendicationSujet()), new ValidateurPorteePlateforme(), new ValidateurLocataire()));
        return new DecodeurSujet(decodeur, plateforme.revendicationSujet());
    }
}
