package ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

/** Montant reçu d'une denrée d'un fournisseur à un site (VF-51) : site, fournisseur, denrée, nom figé à la commande, montant. */
public record AchatPublieVue(UUID site, UUID fournisseur, UUID denree, String nomDenree, BigDecimal montant) {

    public AchatPublieVue {
        Objects.requireNonNull(site, "site");
        Objects.requireNonNull(fournisseur, "fournisseur");
        Objects.requireNonNull(denree, "denree");
        Objects.requireNonNull(nomDenree, "nomDenree");
        Objects.requireNonNull(montant, "montant");
    }
}
