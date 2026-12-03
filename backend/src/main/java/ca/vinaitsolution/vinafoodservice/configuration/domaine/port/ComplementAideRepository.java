package ca.vinaitsolution.vinafoodservice.configuration.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.entite.ComplementAide;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.CleEcran;

import java.util.List;
import java.util.Optional;

/** Compléments d'aide du tenant (MT-11) : un par écran, défini (création ou remplacement), retiré, listé. */
public interface ComplementAideRepository {

    /** Compléments au plus, par tenant (un par écran). */
    int MAXIMUM = 200;

    void enregistrer(ComplementAide complement);

    Optional<ComplementAide> charger(LocataireId locataire, CleEcran cle);

    /** Rend vrai si un complément a été retiré. */
    boolean retirer(LocataireId locataire, CleEcran cle);

    /** Nombre de compléments du tenant (borne des créations). */
    int nombre(LocataireId locataire);

    /** Compléments du tenant par clé, au plus {@link #MAXIMUM}. */
    List<ComplementAide> lister(LocataireId locataire);
}
