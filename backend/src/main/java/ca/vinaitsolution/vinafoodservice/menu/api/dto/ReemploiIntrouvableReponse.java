package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Surplus sans réemploi dans l'horizon (EF-48) : à congeler avant sa date limite, expliqué par ses facteurs. */
public record ReemploiIntrouvableReponse(UUID surplusId, UUID recetteId, String nom, BigDecimal portions, LocalDate congelerAvant,
                                         List<FacteurRecommandationReponse> facteurs) {
}
