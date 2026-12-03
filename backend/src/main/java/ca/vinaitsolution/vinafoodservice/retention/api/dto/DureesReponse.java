package ca.vinaitsolution.vinafoodservice.retention.api.dto;

import java.util.List;
import java.util.Map;

/** Durées actives et d'archivage fixées, catégories proposées, bornes de la durée d'archivage (MT-08 b et c). */
public record DureesReponse(Map<String, Integer> durees, Map<String, Integer> archivages, List<CategorieReponse> categories,
                            int archivageMinimum, int archivageMaximum) {
}
