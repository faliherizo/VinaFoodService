package ca.vinaitsolution.vinafoodservice.integration.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CodeExterne;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.Correspondance;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TableCorrespondances;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeCorrespondance;

/** Correspondances du tenant entre codes comptables et identifiants internes (VF-27) : uniques dans les deux sens, par nature. */
public interface CorrespondanceRepository {

    /** Toutes les correspondances du tenant (au plus {@value TableCorrespondances#MAXIMUM}). */
    TableCorrespondances table(LocataireId locataire);

    /**
     * Définit (ou remplace) l'objet interne de ce code.
     *
     * @throws ca.vinaitsolution.vinafoodservice.integration.domaine.exception.CorrespondanceEnConflit si l'objet a déjà un autre code
     * @throws ca.vinaitsolution.vinafoodservice.integration.domaine.exception.CorrespondancesTropNombreuses au-delà du maximum
     */
    void definir(LocataireId locataire, Correspondance correspondance);

    /** Retire la correspondance de ce code ; faux si elle n'existait pas. */
    boolean retirer(LocataireId locataire, TypeCorrespondance type, CodeExterne code);
}
