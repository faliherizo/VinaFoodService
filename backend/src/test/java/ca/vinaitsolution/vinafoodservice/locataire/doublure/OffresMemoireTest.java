package ca.vinaitsolution.vinafoodservice.locataire.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.OffreLecture;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.ModulesLocataireRepository;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.OffreRepository;

import java.util.UUID;

/** Contrat du catalogue des offres contre la doublure. */
class OffresMemoireTest implements OffreRepositoryContrat {

    private final ModulesLocataireMemoire registre = new ModulesLocataireMemoire();
    private final OffresMemoire memoire = new OffresMemoire(registre);

    @Override
    public OffreRepository offres() {
        return memoire;
    }

    @Override
    public OffreLecture lecture() {
        return memoire;
    }

    @Override
    public ModulesLocataireRepository modules() {
        return registre;
    }

    @Override
    public LocataireId tenantInscrit() {
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        registre.inscrire(locataire);
        return locataire;
    }
}
