package ca.vinaitsolution.vinafoodservice.synchronisation.api.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Réception en cours : commande, numéro, bon de livraison, version lue et articles attendus. */
public record ReceptionPaquetReponse(UUID commandeId, String numero, String numeroBonLivraison, LocalDate livreeLe, long version,
                                     List<ArticlePaquetReponse> articles) {
}
