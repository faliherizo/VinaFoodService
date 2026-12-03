package ca.vinaitsolution.vinafoodservice.commun.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Registre des tenants (module locataire, ADR 0011) : seul un tenant inscrit et actif est servi. */
public interface RegistreLocataires {

    boolean estActif(LocataireId locataire);

    /** L'utilisateur de ce sujet est-il l'administrateur initial désigné à l'inscription du tenant (MT-01, MT-07) ? */
    boolean estAdministrateurInitial(LocataireId locataire, String sujet);
}
