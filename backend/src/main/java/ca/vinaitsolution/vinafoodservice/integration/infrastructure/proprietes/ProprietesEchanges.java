package ca.vinaitsolution.vinafoodservice.integration.infrastructure.proprietes;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * Échanges avec les fournisseurs (VF-28, ADR 0157) : secrets des connecteurs fournis par le coffre (JSON
 * {@code {"<tenant>/<référence>": "<secret>"}}, jamais en base ni dans le dépôt), réseau interne admis (essais seulement), délais de
 * connexion et de réponse, taille maximale d'une réponse, passage planifié et sa cadence.
 */
@ConfigurationProperties("vinafood.echanges")
public record ProprietesEchanges(String secrets, boolean reseauInterneAdmis, Duration delaiConnexion, Duration delaiReponse,
                                 int tailleReponse, boolean planificationActive, Duration intervalle) {

    public ProprietesEchanges {
        secrets = secrets == null ? "" : secrets.strip();
        delaiConnexion = delaiConnexion == null ? Duration.ofSeconds(5) : delaiConnexion;
        delaiReponse = delaiReponse == null ? Duration.ofSeconds(15) : delaiReponse;
        tailleReponse = tailleReponse <= 0 ? 1_048_576 : tailleReponse;
        intervalle = intervalle == null ? Duration.ofMinutes(1) : intervalle;
    }

    @Override
    public String toString() {
        return "ProprietesEchanges[secrets masqués, reseauInterneAdmis=" + reseauInterneAdmis + "]";
    }
}
