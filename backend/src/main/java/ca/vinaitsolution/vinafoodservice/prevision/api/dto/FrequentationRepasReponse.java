package ca.vinaitsolution.vinafoodservice.prevision.api.dto;

import java.util.List;

/** Présences prévues d'un repas (VF-16), base des quantités recommandées : prévision, intervalle, stratégie, repli et facteurs. */
public record FrequentationRepasReponse(int prevision, int minimum, int maximum, String strategie, boolean repli,
                                        List<PrevisionPresencesReponse.Facteur> facteurs) {
}
