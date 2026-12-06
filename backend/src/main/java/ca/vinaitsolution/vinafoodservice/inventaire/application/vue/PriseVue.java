package ca.vinaitsolution.vinafoodservice.inventaire.application.vue;

import java.util.Optional;

/** Prise avec le nom affiché de la personne qui l'a commencée, s'il est connu, et les paramètres qui la gouvernent. */
public record PriseVue(PriseLueVue prise, Optional<String> commenceePar, ParametresInventaireVue parametres) {
}
