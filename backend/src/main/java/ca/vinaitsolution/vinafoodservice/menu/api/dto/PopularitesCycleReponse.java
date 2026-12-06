package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.time.LocalDate;
import java.util.List;

/** Popularité prévue des repas composés d'un cycle, à partir d'une date (VF-17, EF-24). */
public record PopularitesCycleReponse(LocalDate date, List<PopulariteRepasCycleReponse> repas) {
}
