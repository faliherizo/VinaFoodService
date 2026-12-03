package ca.vinaitsolution.vinafoodservice.configuration.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.entite.ComplementAide;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.port.ComplementAideRepository;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.CleEcran;
import ca.vinaitsolution.vinafoodservice.configuration.infrastructure.persistance.depot.ComplementAideDepot;
import ca.vinaitsolution.vinafoodservice.configuration.infrastructure.persistance.jpa.ComplementAideJpa;
import ca.vinaitsolution.vinafoodservice.configuration.infrastructure.persistance.mappeur.ComplementAidePersistanceMappeur;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/** Compléments d'aide sur Spring Data JPA (ADR 0009) : création ou remplacement, retrait, liste bornée ; tenant appliqué (RLS). */
@Repository
public class ComplementAideRepositoryAdaptateur implements ComplementAideRepository {

    private final ComplementAideDepot depot;
    private final PorteeLocataire portee;
    private final ComplementAidePersistanceMappeur mappeur;

    public ComplementAideRepositoryAdaptateur(ComplementAideDepot depot, PorteeLocataire portee, ComplementAidePersistanceMappeur mappeur) {
        this.depot = depot;
        this.portee = portee;
        this.mappeur = mappeur;
    }

    @Override
    @Transactional
    public void enregistrer(ComplementAide complement) {
        portee.appliquer(complement.locataire());
        ComplementAideJpa.Cle cle = new ComplementAideJpa.Cle(complement.locataire().valeur(), complement.cle().valeur());
        String blocs = mappeur.blocs(complement);
        depot.findById(cle).ifPresentOrElse(existant -> existant.remplacer(blocs), () -> depot.save(new ComplementAideJpa(cle, blocs)));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ComplementAide> charger(LocataireId locataire, CleEcran cle) {
        portee.appliquer(locataire);
        return depot.findById(new ComplementAideJpa.Cle(locataire.valeur(), cle.valeur())).map(jpa -> mappeur.complement(locataire, jpa));
    }

    @Override
    @Transactional
    public boolean retirer(LocataireId locataire, CleEcran cle) {
        portee.appliquer(locataire);
        ComplementAideJpa.Cle identifiant = new ComplementAideJpa.Cle(locataire.valeur(), cle.valeur());
        if (!depot.existsById(identifiant)) {
            return false;
        }
        depot.deleteById(identifiant);
        return true;
    }

    @Override
    @Transactional(readOnly = true)
    public int nombre(LocataireId locataire) {
        portee.appliquer(locataire);
        return Math.toIntExact(depot.countByLocataireId(locataire.valeur()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ComplementAide> lister(LocataireId locataire) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdOrderByCleEcranAsc(locataire.valeur(), PageRequest.of(0, MAXIMUM)).stream()
                .map(jpa -> mappeur.complement(locataire, jpa)).toList();
    }
}
