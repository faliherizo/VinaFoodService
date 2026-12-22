package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.ParametresInventaireLecture;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.ParametresInventaireVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.ParametresInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.port.ParametresInventaireRepository;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DelaiEcheance;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SeuilEcart;
import ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.depot.ParametresInventaireDepot;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Paramètres de l'inventaire écrits sur la version lue (ADR 0040) en HQL (ADR 0189) : insertion sur la version 0 (sans effet si la ligne existe),
 * sinon mise à jour conditionnelle ; 0 ligne écrite ⇒ la révision courante nomme son auteur.
 */
@Repository
public class ParametresInventaireRepositoryAdaptateur implements ParametresInventaireRepository, ParametresInventaireLecture {

    private static final String INSERTION = """
            insert into ParametresInventaireJpa (locataireId, seuilEcart, comptageAveugle, delaiEcheance, version, modifiePar, modifieLe)
            values (:locataire, :seuil, :aveugle, :delai, :version, :par, :le) on conflict (locataireId) do nothing""";
    private static final String MISE_A_JOUR = """
            update ParametresInventaireJpa p set p.seuilEcart = :seuil, p.comptageAveugle = :aveugle, p.delaiEcheance = :delai,
              p.version = :version, p.modifiePar = :par, p.modifieLe = :le
            where p.locataireId = :locataire and p.version = :versionLue""";

    private final ParametresInventaireDepot depot;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    public ParametresInventaireRepositoryAdaptateur(ParametresInventaireDepot depot, EntityManager entites, PorteeLocataire portee) {
        this.depot = depot;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public ParametresInventaire charger(LocataireId locataire) {
        portee.appliquer(locataire);
        return depot.findByLocataireId(locataire.valeur()).map(ligne -> new ParametresInventaire(locataire,
                        new SeuilEcart(ligne.seuilEcart()), ligne.comptageAveugle(), new DelaiEcheance(ligne.delaiEcheance()), new Revision(new VersionAgregat(ligne.version()),
                        Optional.of(new Acteur(ligne.modifiePar())), ligne.modifieLe())))
                .orElseGet(() -> ParametresInventaire.parDefaut(locataire));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ParametresInventaireVue> parametres(LocataireId locataire) {
        portee.appliquer(locataire);
        return depot.findByLocataireId(locataire.valeur())
                .map(ligne -> new ParametresInventaireVue(ligne.seuilEcart(), ligne.comptageAveugle(), ligne.delaiEcheance(),
                        ligne.version()));
    }

    @Override
    @Transactional
    public void enregistrer(ParametresInventaire parametres, VersionAgregat versionLue) {
        portee.appliquer(parametres.locataire());
        boolean estPremiere = versionLue.equals(VersionAgregat.INITIALE);
        Query ecriture = entites.createQuery(estPremiere ? INSERTION : MISE_A_JOUR);
        if (!estPremiere) {
            ecriture.setParameter("versionLue", versionLue.numero());
        }
        Revision revision = parametres.revision();
        int ecrites = ecriture.setParameter("locataire", parametres.locataire().valeur())
                .setParameter("seuil", parametres.seuil().pourcentage()).setParameter("aveugle", parametres.estComptageAveugle())
                .setParameter("delai", parametres.delaiEcheance().jours())
                .setParameter("version", revision.version().numero())
                .setParameter("par", revision.auteur().map(Acteur::sujet).orElseThrow()).setParameter("le", revision.le())
                .executeUpdate();
        if (ecrites == 0) {
            entites.clear();
            throw charger(parametres.locataire()).revision().concurrente();
        }
    }
}
