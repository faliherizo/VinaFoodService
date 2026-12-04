package ca.vinaitsolution.vinafoodservice.tarification.api.traducteur;

import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;

import java.util.Optional;

/** Écritures de la tarification sur la version lue (ADR 0040) : {@code If-Match} reçu, nouvelle version rendue en {@code ETag}. */
public final class EcritureVersionneeTraducteur {

    public static final String VERSION_LUE = "Version lue (ETag), étiquette forte : \"3\"";

    private EcritureVersionneeTraducteur() {
    }

    public static VersionAgregat versionLue(String siCorrespond) {
        return VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond));
    }

    public static ResponseEntity<Void> enregistree(long version) {
        return ResponseEntity.noContent().header(HttpHeaders.ETAG, VersionTraducteur.etiquette(new VersionAgregat(version))).build();
    }
}
