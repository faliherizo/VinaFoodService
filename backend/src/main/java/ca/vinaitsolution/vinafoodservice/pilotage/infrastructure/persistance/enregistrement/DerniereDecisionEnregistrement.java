package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.enregistrement;

/** Dernière décision prise sur une clé d'alerte (accusé) ou d'anomalie (traitement). */
public record DerniereDecisionEnregistrement(String cle, String decision) {
}
