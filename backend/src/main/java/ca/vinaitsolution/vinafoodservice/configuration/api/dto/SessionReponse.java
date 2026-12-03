package ca.vinaitsolution.vinafoodservice.configuration.api.dto;

import java.util.List;

/** Session : sujet, permissions effectives et indicateurs visibles du tableau de bord, dans l'ordre. */
public record SessionReponse(String sujet, List<String> permissions, List<String> indicateurs) {
}
