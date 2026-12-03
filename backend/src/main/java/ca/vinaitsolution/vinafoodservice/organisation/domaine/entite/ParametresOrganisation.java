package ca.vinaitsolution.vinafoodservice.organisation.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.CatalogueTypesId;

import java.util.Objects;
import java.util.Optional;

/**
 * Paramètres de structure propres au tenant. Le catalogue des types d'installation n'est jamais nommé par le logiciel : le
 * tenant désigne lui-même lequel de ses catalogues joue ce rôle, ou aucun (installations sans type).
 */
public final class ParametresOrganisation {

    private final LocataireId locataire;
    private Optional<CatalogueTypesId> catalogueTypes;

    public ParametresOrganisation(LocataireId locataire, Optional<CatalogueTypesId> catalogueTypes) {
        this.locataire = Objects.requireNonNull(locataire, "locataire");
        this.catalogueTypes = Objects.requireNonNull(catalogueTypes, "catalogueTypes");
    }

    /** Paramètres d'un tenant qui n'a encore rien désigné. */
    public static ParametresOrganisation initiaux(LocataireId locataire) {
        return new ParametresOrganisation(locataire, Optional.empty());
    }

    /** Désigne le catalogue des types d'installation, ou retire la désignation ({@code Optional.empty()}). */
    public void designerCatalogueTypes(Optional<CatalogueTypesId> catalogue) {
        catalogueTypes = Objects.requireNonNull(catalogue, "catalogue");
    }

    public LocataireId locataire() {
        return locataire;
    }

    public Optional<CatalogueTypesId> catalogueTypes() {
        return catalogueTypes;
    }
}
