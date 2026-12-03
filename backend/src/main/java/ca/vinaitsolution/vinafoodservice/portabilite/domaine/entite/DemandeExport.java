package ca.vinaitsolution.vinafoodservice.portabilite.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.portabilite.domaine.valeur.ExportId;
import ca.vinaitsolution.vinafoodservice.portabilite.domaine.valeur.MotifExport;

import java.time.Instant;
import java.util.Objects;

/** Demande d'export complet consignée avant la divulgation (MT-09 a, règle 4) : qui, pourquoi, quand. */
public record DemandeExport(ExportId id, LocataireId locataire, Acteur acteur, MotifExport motif, Instant demandeeLe) {

    public DemandeExport {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(acteur, "acteur");
        Objects.requireNonNull(motif, "motif");
        Objects.requireNonNull(demandeeLe, "demandeeLe");
    }
}
