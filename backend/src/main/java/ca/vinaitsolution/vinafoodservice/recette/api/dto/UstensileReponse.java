package ca.vinaitsolution.vinafoodservice.recette.api.dto;

import java.util.UUID;

/** Ustensile de service et leur nombre par portion (EF-06). */
public record UstensileReponse(UUID ustensileId, int nombre) {
}
