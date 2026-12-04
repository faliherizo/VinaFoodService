package ca.vinaitsolution.vinafoodservice.locataire.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.Decompte;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.JourReleve;

import java.util.Objects;

/**
 * Relevé quotidien des licences d'un tenant (ENF-16, ADR 0114) : utilisateurs actifs à l'instant du relevé et sites actifs au jour du
 * relevé. Identifié par le tenant et le jour ; immuable une fois pris, jamais modifié ni supprimé (ajout seul).
 */
public record ReleveLicences(LocataireId locataire, JourReleve moment, Decompte utilisateursActifs, Decompte sitesActifs) {

    public ReleveLicences {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(moment, "moment");
        Objects.requireNonNull(utilisateursActifs, "utilisateursActifs");
        Objects.requireNonNull(sitesActifs, "sitesActifs");
    }
}
