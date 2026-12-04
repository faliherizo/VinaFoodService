package ca.vinaitsolution.vinafoodservice.catalogue.api.dto;

import java.util.List;

/** Listes de choix du catalogue : catégories, unités, allergènes et fournisseurs du tenant. */
public record ReferencesReponse(List<ReferenceReponse> categories, List<ReferenceReponse> unites, List<ReferenceReponse> allergenes,
                                List<FournisseurReponse> fournisseurs) {
}
