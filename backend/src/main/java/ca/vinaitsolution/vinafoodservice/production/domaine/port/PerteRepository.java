package ca.vinaitsolution.vinafoodservice.production.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.production.domaine.entite.Perte;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.PerteId;

import java.util.Optional;

/** Registre des pertes du tenant (EF-46), en ajout seul : aucune écriture n'est modifiée ni supprimée. */
public interface PerteRepository {

    Optional<Perte> parId(LocataireId locataire, PerteId id);

    /** Vrai si une écriture corrige déjà cette perte. */
    boolean estCorrigee(LocataireId locataire, PerteId id);

    /**
     * Ajoute une écriture.
     *
     * @throws ca.vinaitsolution.vinafoodservice.production.domaine.exception.PerteDejaCorrigee si l'écriture corrige une perte
     *                                                                                        qu'une autre correction a remplacée
     *                                                                                        entre-temps
     */
    void ajouter(Perte perte);
}
