package ca.vinaitsolution.vinafoodservice.finance.application.vue;

import java.util.UUID;

/** Transfert envoyé : identifiant, numéro lisible et état (à approuver ou en transit). */
public record TransfertCreeVue(UUID id, String numero, String etat) {
}
