package ca.vinaitsolution.vinafoodservice.integration.application.critere;

import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Filtres de la liste des avis : numéro de commande, et sites de la portée de l'utilisateur (vide : tout le tenant). */
public record CriteresAvis(Optional<String> numeroCommande, Optional<Set<UUID>> sites) {

    public CriteresAvis {
        Objects.requireNonNull(numeroCommande, "numeroCommande");
        Objects.requireNonNull(sites, "sites");
        sites = sites.map(Set::copyOf);
    }
}
