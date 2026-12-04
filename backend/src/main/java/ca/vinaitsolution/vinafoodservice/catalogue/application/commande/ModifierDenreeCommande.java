package ca.vinaitsolution.vinafoodservice.catalogue.application.commande;

import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Code, nom, catégorie et allergènes d'une denrée, saisis sur la version {@code versionLue} par {@code auteur} (ADR 0040). */
public record ModifierDenreeCommande(LocataireId locataire, DenreeId denree, Saisie saisie, VersionAgregat versionLue, Acteur auteur) {

    /** La fiche telle que reçue. */
    public record Saisie(String code, String nom, Optional<UUID> categorieId, List<AllergeneSaisi> allergenes) {

        public Saisie {
            allergenes = List.copyOf(allergenes);
        }
    }

    /** Un allergène déclaré et sa présence ({@code CONTIENT} ou {@code TRACES}). */
    public record AllergeneSaisi(Optional<UUID> allergeneId, String presence) {
    }
}
