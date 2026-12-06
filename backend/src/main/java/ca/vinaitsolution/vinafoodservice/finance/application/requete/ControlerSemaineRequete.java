package ca.vinaitsolution.vinafoodservice.finance.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Contrôle d'une semaine ISO ({@code AAAA-Wss}), filtré par fournisseur et par site, écarts seulement ou non, et page des lignes. */
public record ControlerSemaineRequete(LocataireId locataire, Optional<String> semaine, Filtre filtre, Pagination pagination) {

    /** Fournisseur, site et « écarts seulement ». */
    public record Filtre(Optional<UUID> fournisseur, Optional<UUID> site, boolean ecartsSeulement) {

        public Filtre {
            Objects.requireNonNull(fournisseur, "fournisseur");
            Objects.requireNonNull(site, "site");
        }
    }
}
