package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.util.List;

/** Types de repas, familles d'aliments, types de plat et types de site (VF-90) du tenant ; une liste est vide sans désignation. */
public record ReferencesMenuReponse(List<ReferenceMenuReponse> typesRepas, List<ReferenceMenuReponse> familles,
                                    List<ReferenceMenuReponse> typesPlat, List<ReferenceMenuReponse> typesSite) {
}
