package ca.vinaitsolution.vinafoodservice.inventaire.api.dto;

import java.util.UUID;

/** Origine d'un mouvement : type ({@code PRISE}, {@code RECEPTION}…) et identifiant de l'objet d'origine. */
public record OrigineReponse(String type, UUID id) {
}
