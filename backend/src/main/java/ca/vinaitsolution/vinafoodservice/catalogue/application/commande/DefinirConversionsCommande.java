package ca.vinaitsolution.vinafoodservice.catalogue.application.commande;

import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Conversions d'une denrée vers son unité principale (ADR 0103), saisies sur la version {@code versionLue} ; elles remplacent les précédentes. */
public record DefinirConversionsCommande(LocataireId locataire, DenreeId denree, List<ConversionSaisie> conversions,
                                         VersionAgregat versionLue, Acteur auteur) {

    public DefinirConversionsCommande {
        conversions = List.copyOf(conversions);
    }

    /** « 1 unité = facteur × unité principale ». */
    public record ConversionSaisie(Optional<UUID> uniteId, BigDecimal facteur) {
    }
}
