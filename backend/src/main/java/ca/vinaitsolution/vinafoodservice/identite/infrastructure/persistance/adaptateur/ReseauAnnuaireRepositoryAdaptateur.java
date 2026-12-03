package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.CorrespondanceGroupe;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.PlageReseauInterne;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.CorrespondanceExistante;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.PlageExistante;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.CorrespondanceGroupeRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.PlageReseauRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CorrespondanceGroupeId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.PlageReseauId;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot.CorrespondanceGroupeDepot;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot.PlageReseauInterneDepot;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.mappeur.AnnuairePersistanceMappeur;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/** Correspondances groupe → rôle et plages internes du tenant (EF-31, EF-33), dans la portée du tenant. */
@Repository
public class ReseauAnnuaireRepositoryAdaptateur implements CorrespondanceGroupeRepository, PlageReseauRepository {

    private final CorrespondanceGroupeDepot correspondances;
    private final PlageReseauInterneDepot plages;
    private final PorteeLocataire portee;

    public ReseauAnnuaireRepositoryAdaptateur(CorrespondanceGroupeDepot correspondances, PlageReseauInterneDepot plages,
                                              PorteeLocataire portee) {
        this.correspondances = correspondances;
        this.plages = plages;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(CorrespondanceGroupe correspondance) {
        portee.appliquer(correspondance.locataire());
        if (correspondances.inserer(correspondance.locataire().valeur(), correspondance.id().valeur(),
                correspondance.groupe().valeur(), correspondance.role().valeur()) == 0) {
            throw new CorrespondanceExistante();
        }
    }

    @Override
    @Transactional
    public boolean retirer(LocataireId locataire, CorrespondanceGroupeId id) {
        portee.appliquer(locataire);
        return correspondances.supprimer(locataire.valeur(), id.valeur()) > 0;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CorrespondanceGroupe> correspondances(LocataireId locataire) {
        portee.appliquer(locataire);
        return correspondances.findFirst500ByLocataireIdOrderByGroupe(locataire.valeur()).stream()
                .map(AnnuairePersistanceMappeur::correspondance).toList();
    }

    @Override
    @Transactional
    public void ajouter(PlageReseauInterne plage) {
        portee.appliquer(plage.locataire());
        if (plages.inserer(plage.locataire().valeur(), plage.id().valeur(), plage.plage().texte(), plage.libelle()) == 0) {
            throw new PlageExistante();
        }
    }

    @Override
    @Transactional
    public boolean retirer(LocataireId locataire, PlageReseauId id) {
        portee.appliquer(locataire);
        return plages.supprimer(locataire.valeur(), id.valeur()) > 0;
    }

    @Override
    @Transactional(readOnly = true)
    public List<PlageReseauInterne> plages(LocataireId locataire) {
        portee.appliquer(locataire);
        return plages.findFirst200ByLocataireIdOrderByPlage(locataire.valeur()).stream().map(AnnuairePersistanceMappeur::plage)
                .flatMap(Optional::stream).toList();
    }
}
