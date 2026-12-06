package ca.vinaitsolution.vinafoodservice.production.api.dto;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Référentiels d'un site pour la production : valeurs (retirées comprises, {@code enVigueur} faux) des catalogues désignés, lieux
 * de stockage du site, et rôles non désignés.
 */
public record ReferencesProductionReponse(List<Reference> typesRepas, List<Reference> categoriesPerte, List<Reference> causesPerte,
                                          List<Reference> unites, List<Lieu> lieux, List<String> cataloguesManquants) {

    /** Valeur d'un référentiel du tenant. */
    public record Reference(UUID id, String code, Map<String, String> libelles, boolean enVigueur) {
    }

    /** Lieu de stockage ; {@code typeId} nul s'il n'est pas typé. */
    public record Lieu(UUID id, String code, String nom, UUID typeId) {
    }
}
