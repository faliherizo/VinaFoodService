package ca.vinaitsolution.vinafoodservice.pilotage.application.port;

import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.RapportCoutsVue;

/** Mise en forme d'un rapport produit, dans la langue demandée (fr-CA ou en-CA) : CSV sans formule, PDF balisé (PDF/UA). */
public interface RenduRapport {

    byte[] csv(RapportCoutsVue rapport, String langue);

    byte[] pdf(RapportCoutsVue rapport, String langue);
}
