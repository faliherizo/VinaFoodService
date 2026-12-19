package ca.vinaitsolution.vinafoodservice.finance.application.port;

import ca.vinaitsolution.vinafoodservice.finance.application.vue.ControleCompletVue;

/** Mise en forme du contrôle d'une semaine (VF-41) : CSV du socle, en-têtes et libellés dans la langue demandée. */
public interface RenduControlePrix {

    byte[] csv(ControleCompletVue controle, String langue);
}
