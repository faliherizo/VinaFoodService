package ca.vinaitsolution.vinafoodservice.integration.application.vue;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Commande envoyée à un fournisseur, attendue à la livraison (VF-09, VF-10) : identifiant, numéro, site et lignes. */
public record CommandeAttendueVue(UUID id, String numero, UUID site, List<LigneCommandeeVue> lignes) {

    public CommandeAttendueVue {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(numero, "numero");
        Objects.requireNonNull(site, "site");
        lignes = List.copyOf(lignes);
    }
}
