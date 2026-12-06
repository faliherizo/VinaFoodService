package ca.vinaitsolution.vinafoodservice.synchronisation.application.vue;

import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur.StatutOperation;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Résultat du rejeu d'une saisie : statut ; code du refus ou du conflit ; version de la ressource après une saisie appliquée qui en
 * porte une ; donnée du serveur en conflit (auteur et instant), pour que la personne choisisse.
 */
public record ResultatOperationVue(UUID operationId, StatutOperation statut, Optional<String> code, Optional<Long> version,
                                   Optional<ConflitServeur> conflit) {

    /** Auteur (nom affiché) et instant de la donnée du serveur. */
    public record ConflitServeur(Optional<String> auteur, Instant modifieLe) {

        public ConflitServeur {
            Objects.requireNonNull(auteur, "auteur");
            Objects.requireNonNull(modifieLe, "modifieLe");
        }
    }

    public ResultatOperationVue {
        Objects.requireNonNull(operationId, "operationId");
        Objects.requireNonNull(statut, "statut");
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(version, "version");
        Objects.requireNonNull(conflit, "conflit");
    }

    public static ResultatOperationVue appliquee(UUID operationId, Optional<Long> version) {
        return new ResultatOperationVue(operationId, StatutOperation.APPLIQUEE, Optional.empty(), version, Optional.empty());
    }

    public static ResultatOperationVue doublon(UUID operationId) {
        return new ResultatOperationVue(operationId, StatutOperation.DOUBLON, Optional.empty(), Optional.empty(), Optional.empty());
    }

    public static ResultatOperationVue refusee(UUID operationId, String code) {
        return new ResultatOperationVue(operationId, StatutOperation.REFUSEE, Optional.of(code), Optional.empty(), Optional.empty());
    }

    public static ResultatOperationVue conflit(UUID operationId, String code, Optional<ConflitServeur> conflit) {
        return new ResultatOperationVue(operationId, StatutOperation.CONFLIT, Optional.of(code), Optional.empty(), conflit);
    }
}
