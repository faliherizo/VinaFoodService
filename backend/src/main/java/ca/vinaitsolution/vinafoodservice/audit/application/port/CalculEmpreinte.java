package ca.vinaitsolution.vinafoodservice.audit.application.port;

/** Fonction d'empreinte de la chaîne du journal (MT-05, règle 3) : SHA-256 hexadécimal en infrastructure. */
public interface CalculEmpreinte {

    String empreinte(String texte);
}
