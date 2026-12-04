package ca.vinaitsolution.vinafoodservice.identite.application.vue;

/** Protection de l'administration du tenant : second facteur exigé, preuve attendue du fournisseur fédéré (ENF-10). */
public record ProtectionAdministrationVue(boolean secondFacteurExige, String preuve) {
}
