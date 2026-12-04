package ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.proprietes;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Gabarit appliqué à chaque tenant inscrit (VF-00b) : un choix de configuration, jamais une condition dans le code. */
@ConfigurationProperties("vinafood.referentiel")
public record ProprietesGabarit(String gabarit) {
}
