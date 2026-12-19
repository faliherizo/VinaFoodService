package ca.vinaitsolution.vinafoodservice.traiteur.api.dto;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Référentiels d'une demande de traiteur : types de service et unités (valeurs retirées comprises, {@code enVigueur} faux) des
 * catalogues désignés, sites ouverts de la portée, délai minimal du tenant en heures, activation de l'avis au résident par courriel
 * (le formulaire n'offre l'adresse que s'il est actif, ADR 0171), et rôles non désignés.
 */
public record ReferencesTraiteurReponse(List<ReferenceTraiteur> typesTraiteur, List<ReferenceTraiteur> unites, List<SiteTraiteur> sites,
                                        int delaiMinimalHeures, boolean avisCourrielResident, List<String> cataloguesManquants) {

    /** Valeur d'un référentiel du tenant. */
    public record ReferenceTraiteur(UUID id, String code, Map<String, String> libelles, boolean enVigueur) {
    }

    /** Site ouvert où la personne peut demander ou lire les demandes. */
    public record SiteTraiteur(UUID id, String nom) {
    }
}
