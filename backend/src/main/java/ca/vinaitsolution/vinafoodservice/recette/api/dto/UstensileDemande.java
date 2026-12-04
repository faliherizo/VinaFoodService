package ca.vinaitsolution.vinafoodservice.recette.api.dto;

import java.util.UUID;

/** Ustensile de service et leur nombre par portion. */
public record UstensileDemande(UUID ustensileId, Integer nombre) {
}
