package ca.vinaitsolution.vinafoodservice.synchronisation.api.dto;

import java.math.BigDecimal;
import java.util.UUID;

/** Article attendu : denrée, format, quantité commandée et quantité livrée au dernier constat (absente sans constat). */
public record ArticlePaquetReponse(UUID denreeId, String denreeNom, String format, BigDecimal commandee, BigDecimal livree) {
}
