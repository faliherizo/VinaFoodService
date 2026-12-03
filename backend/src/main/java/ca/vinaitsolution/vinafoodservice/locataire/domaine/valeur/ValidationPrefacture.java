package ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur;

import java.time.Instant;
import java.util.Objects;

/** Validation d'une préfacture : opératrice et instant (MT-10 c, règle 4). */
public record ValidationPrefacture(String par, Instant le) {

    public ValidationPrefacture {
        Objects.requireNonNull(par, "par");
        Objects.requireNonNull(le, "le");
    }
}
