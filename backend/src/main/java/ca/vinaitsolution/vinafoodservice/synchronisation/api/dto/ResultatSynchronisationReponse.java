package ca.vinaitsolution.vinafoodservice.synchronisation.api.dto;

import java.util.UUID;

/**
 * Résultat d'une saisie : {@code APPLIQUEE}, {@code DOUBLON}, {@code CONFLIT} ou {@code REFUSEE} ; code du refus ou du conflit ;
 * version de la ressource après une saisie appliquée qui en porte une ; donnée du serveur en conflit.
 */
public record ResultatSynchronisationReponse(UUID operationId, String statut, String code, Long version,
                                             ConflitSynchronisationReponse conflit) {
}
