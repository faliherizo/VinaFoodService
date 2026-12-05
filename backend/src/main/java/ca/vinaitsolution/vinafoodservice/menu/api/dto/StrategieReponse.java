package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.util.List;

/** Stratégie de composition du logiciel : paramètres admis et exigés, bornes du seuil (nulles sans seuil). */
public record StrategieReponse(String code, List<String> parametres, List<String> parametresExiges, Integer seuilMinimum,
                               Integer seuilMaximum) {
}
