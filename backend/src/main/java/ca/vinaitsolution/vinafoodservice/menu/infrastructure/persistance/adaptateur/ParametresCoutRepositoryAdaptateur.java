package ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.menu.application.port.ParametresCoutLecture;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ParametresCoutVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.ParametresCoutConvive;
import ca.vinaitsolution.vinafoodservice.menu.domaine.port.ParametresCoutRepository;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.depot.ParametresCoutDepot;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.jpa.ParametresCoutJpa;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Paramètres du coût par convive (VF-89) écrits sur la version lue (ADR 0040) : insertion sur la version 0 (sans effet si la ligne
 * existe), sinon mise à jour conditionnelle ; 0 ligne écrite ⇒ la révision courante nomme son auteur.
 */
@Repository
public class ParametresCoutRepositoryAdaptateur implements ParametresCoutRepository, ParametresCoutLecture {

    private final ParametresCoutDepot depot;
    private final PorteeLocataire portee;

    public ParametresCoutRepositoryAdaptateur(ParametresCoutDepot depot, PorteeLocataire portee) {
        this.depot = depot;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ParametresCoutConvive> charger(LocataireId locataire) {
        portee.appliquer(locataire);
        return depot.findByLocataireId(locataire.valeur()).map(ligne -> new ParametresCoutConvive(new LocataireId(ligne.locataireId()),
                ligne.strategie(), new Revision(new VersionAgregat(ligne.version()), Optional.of(new Acteur(ligne.modifiePar())),
                ligne.modifieLe())));
    }

    @Override
    @Transactional
    public void enregistrer(ParametresCoutConvive parametres, VersionAgregat versionLue) {
        portee.appliquer(parametres.locataire());
        Revision revision = parametres.revision();
        ParametresCoutJpa enregistrement = new ParametresCoutJpa(parametres.locataire().valeur(), parametres.strategie(),
                new ParametresCoutJpa.Revision(revision.version().numero(), revision.auteur().map(Acteur::sujet).orElseThrow(), revision.le()));
        int ecrites = versionLue.equals(VersionAgregat.INITIALE) ? depot.inserer(enregistrement)
                : depot.mettreAJour(enregistrement, versionLue.numero());
        if (ecrites == 0) {
            throw charger(parametres.locataire()).orElseGet(() -> ParametresCoutConvive.parDefaut(parametres.locataire())).revision()
                    .concurrente();
        }
    }

    @Override
    @Transactional(readOnly = true)
    public ParametresCoutVue parametres(LocataireId locataire) {
        ParametresCoutConvive lus = charger(locataire).orElseGet(() -> ParametresCoutConvive.parDefaut(locataire));
        return new ParametresCoutVue(lus.strategie(), lus.revision().version().numero());
    }
}
