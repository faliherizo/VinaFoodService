package ca.vinaitsolution.vinafoodservice.catalogue.application.commande;

import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Valeurs nutritives d'une denrée (EF-30), saisies sur la version {@code versionLue} ; elles remplacent les précédentes. */
public record DefinirValeursNutritivesCommande(LocataireId locataire, DenreeId denree, Saisie saisie, VersionAgregat versionLue,
                                               Acteur auteur) {

    /** Base ({@code CENT_GRAMMES} ou {@code PORTION}), portion, source et nutriments, tels que reçus. */
    public record Saisie(String base, Optional<PortionSaisie> portion, Optional<String> source, List<NutrimentSaisi> nutriments) {

        public Saisie {
            nutriments = List.copyOf(nutriments);
        }
    }

    public record PortionSaisie(BigDecimal valeur, Optional<UUID> uniteId) {
    }

    public record NutrimentSaisi(String nutriment, BigDecimal quantite) {
    }
}
