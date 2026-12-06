package ca.vinaitsolution.vinafoodservice.traiteur.application.vue;

import java.math.BigDecimal;

/** Coût par portion publié d'un mets au site et à la date des prix ; partiel si un ingrédient n'est pas chiffré (ADR 0116). */
public record CoutPortionTraiteurVue(BigDecimal coutParPortion, boolean estPartiel) {
}
