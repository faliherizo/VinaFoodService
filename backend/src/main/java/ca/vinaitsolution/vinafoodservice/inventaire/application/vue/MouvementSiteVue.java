package ca.vinaitsolution.vinafoodservice.inventaire.application.vue;

import java.util.Optional;

/** Mouvement du site avec le nom de la denrée et le nom affiché de son auteur, s'ils sont connus. */
public record MouvementSiteVue(MouvementLuVue mouvement, Optional<String> nomDenree, Optional<String> auteur) {
}
