package ca.vinaitsolution.vinafoodservice.integration.application.port;

import ca.vinaitsolution.vinafoodservice.integration.application.vue.BonAEnvoyerVue;

/** Contenu transmis pour un bon (JSON documenté, ADR 0157), figé à la programmation de l'envoi. */
public interface ContenusBons {

    String rediger(BonAEnvoyerVue bon);
}
