package ca.vinaitsolution.vinafoodservice.tarification.application.vue;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

/** Prix convenu publié (VF-21) : article, prix par unité de commande, tolérance en pourcentage et contrat qui le fixe. */
public record PrixConvenuPublieVue(UUID article, BigDecimal prix, BigDecimal tolerance, UUID contrat, String numeroContrat) {

    public PrixConvenuPublieVue {
        Objects.requireNonNull(article, "article");
        Objects.requireNonNull(prix, "prix");
        Objects.requireNonNull(tolerance, "tolerance");
        Objects.requireNonNull(contrat, "contrat");
        Objects.requireNonNull(numeroContrat, "numeroContrat");
    }
}
