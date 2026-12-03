package ca.vinaitsolution.vinafoodservice.locataire.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.Prefacture;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.Periode;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.PrefactureId;

import java.util.Optional;

/** Préfactures des tenants (ADR 0021), pièces de l'éditeur conservées hors des données du tenant. */
public interface PrefactureRepository {

    /** Ajoute ou remplace la préfacture de même identifiant. */
    void enregistrer(Prefacture prefacture);

    Optional<Prefacture> charger(PrefactureId id);

    /** Préfacture du tenant pour la période, s'il en existe une. */
    Optional<Prefacture> chargerPour(LocataireId locataire, Periode periode);
}
