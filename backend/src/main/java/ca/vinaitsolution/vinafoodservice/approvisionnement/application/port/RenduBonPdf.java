package ca.vinaitsolution.vinafoodservice.approvisionnement.application.port;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.BonCommandeVue;

/** Rendu du bon de commande en PDF accessible (PDF/A-2b et PDF/UA, ADR 0028), textes dans la langue demandée (fr-CA ou en-CA). */
public interface RenduBonPdf {

    byte[] rendre(BonCommandeVue bon);
}
