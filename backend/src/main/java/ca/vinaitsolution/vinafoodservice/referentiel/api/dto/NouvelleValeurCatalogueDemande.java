package ca.vinaitsolution.vinafoodservice.referentiel.api.dto;

import java.time.LocalDate;
import java.util.Map;

/** Sans ordre, la valeur se range en tête (0) ; sans date d'effet, elle est en vigueur dès aujourd'hui. */
public record NouvelleValeurCatalogueDemande(String code, Map<String, String> libelles, Integer ordre, LocalDate effetDu) {
}
