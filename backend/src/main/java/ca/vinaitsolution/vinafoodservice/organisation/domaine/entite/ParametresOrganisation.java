package ca.vinaitsolution.vinafoodservice.organisation.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.CatalogueTypesId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.UsageCatalogue;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Paramètres de structure propres au tenant. Aucun catalogue n'est nommé par le logiciel : pour chaque usage (types de site,
 * types de lieu de stockage), le tenant désigne lequel de ses catalogues le remplit, ou aucun (structures sans type).
 */
public final class ParametresOrganisation {

    private final LocataireId locataire;
    private final Map<UsageCatalogue, CatalogueTypesId> designes = new EnumMap<>(UsageCatalogue.class);

    public ParametresOrganisation(LocataireId locataire, Map<UsageCatalogue, CatalogueTypesId> designes) {
        this.locataire = Objects.requireNonNull(locataire, "locataire");
        this.designes.putAll(designes);
    }

    /** Paramètres d'un tenant qui n'a encore rien désigné. */
    public static ParametresOrganisation initiaux(LocataireId locataire) {
        return new ParametresOrganisation(locataire, Map.of());
    }

    /** Désigne le catalogue d'un usage, ou retire la désignation ({@code Optional.empty()}). */
    public void designer(UsageCatalogue usage, Optional<CatalogueTypesId> catalogue) {
        Objects.requireNonNull(usage, "usage");
        catalogue.ifPresentOrElse(id -> designes.put(usage, id), () -> designes.remove(usage));
    }

    public LocataireId locataire() {
        return locataire;
    }

    public Optional<CatalogueTypesId> catalogue(UsageCatalogue usage) {
        return Optional.ofNullable(designes.get(usage));
    }
}
