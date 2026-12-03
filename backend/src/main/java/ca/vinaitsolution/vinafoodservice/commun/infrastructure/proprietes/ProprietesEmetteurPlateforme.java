package ca.vinaitsolution.vinafoodservice.commun.infrastructure.proprietes;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Objects;

/** Émetteur des jetons de la console de l'éditeur (ADR 0011, ADR 0036) ; l'audience est obligatoire. */
@ConfigurationProperties("vinafood.securite.jeton")
public record ProprietesEmetteurPlateforme(String emetteur, String clesPubliques, String audience, String revendicationSujet) {

    public ProprietesEmetteurPlateforme {
        revendicationSujet = Objects.requireNonNullElse(revendicationSujet, "sub");
    }
}
