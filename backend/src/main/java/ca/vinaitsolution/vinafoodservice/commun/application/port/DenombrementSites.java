package ca.vinaitsolution.vinafoodservice.commun.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.time.LocalDate;

/**
 * Le nombre de sites du tenant <strong>actifs</strong> au jour donné (VF-32, ADR 0114) : ouverts au plus tard ce jour et non fermés ce
 * jour (fin exclue). Un décompte, jamais une liste ; zéro pour un tenant sans site. Port commun publié par {@code organisation}, comme
 * {@link LicencesActives} l'est par {@code identite} : déclaré dans {@code organisation}, il fermerait le cycle
 * locataire → organisation → referentiel → locataire.
 */
public interface DenombrementSites {

    long actifsLe(LocataireId locataire, LocalDate jour);
}
