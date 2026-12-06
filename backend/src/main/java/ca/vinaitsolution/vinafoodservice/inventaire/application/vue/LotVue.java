package ca.vinaitsolution.vinafoodservice.inventaire.application.vue;

import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Echeance;

import java.util.Optional;

/** Lot d'un site (EF-34) nommé : code et nom de la denrée, nom du lieu, échéance vue d'aujourd'hui (délai du tenant). */
public record LotVue(LotLuVue lot, String code, String nom, Optional<String> nomLieu, Optional<Echeance> echeance) {
}
