package ca.vinaitsolution.vinafoodservice.catalogue.application.commande;

import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

/** Nouvel article d'un fournisseur pour une denrée (EF-29), saisi sur la version {@code versionLue}. */
public record AjouterArticleCommande(LocataireId locataire, DenreeId denree, Saisie saisie, VersionAgregat versionLue, Acteur auteur) {

    /** Fournisseur, code produit, format, unité de commande et nombre d'unités principales par unité de commande. */
    public record Saisie(Optional<UUID> fournisseurId, String codeProduit, String format, Optional<UUID> uniteCommandeId,
                         BigDecimal facteur) {
    }
}
