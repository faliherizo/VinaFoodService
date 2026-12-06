package ca.vinaitsolution.vinafoodservice.inventaire.api.dto;

import java.util.UUID;

/** Bilan d'une denrée sur la période (EF-35). */
public record BilanDenreeReponse(UUID denreeId, String code, String nom, UUID unitePrincipaleId, QuantiteValeurReponse entrees,
                                 QuantiteValeurReponse utilisations, QuantiteValeurReponse corrections) {
}
