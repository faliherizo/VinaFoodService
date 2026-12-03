package ca.vinaitsolution.vinafoodservice.support;

import ca.vinaitsolution.vinafoodservice.commun.application.port.RegistreLocataires;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Set;

/** Doublure du registre des tenants : tenants actifs fixés, aucun administrateur initial. */
public record RegistreLocatairesFixe(Set<LocataireId> actifs) implements RegistreLocataires {

    @Override
    public boolean estActif(LocataireId locataire) {
        return actifs.contains(locataire);
    }

    @Override
    public boolean estAdministrateurInitial(LocataireId locataire, String sujet) {
        return false;
    }
}
