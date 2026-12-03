package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteePlateforme;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.PrefactureLecture;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.PrefactureVue;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.Prefacture;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.PrefactureRepository;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.Periode;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.PrefactureId;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.depot.PrefactureDepot;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.mappeur.PrefactureMappeur;
import jakarta.persistence.EntityManager;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Optional;

/** Préfactures sur Spring Data JPA (ADR 0009), en portée plateforme (ADR 0021). */
@Repository
public class PrefactureRepositoryAdaptateur implements PrefactureRepository, PrefactureLecture {

    private final PrefactureDepot depot;
    private final EntityManager entites;
    private final PorteePlateforme portee;
    private final PrefactureMappeur mappeur;

    public PrefactureRepositoryAdaptateur(PrefactureDepot depot, EntityManager entites, PorteePlateforme portee, JsonMapper json) {
        this.depot = depot;
        this.entites = entites;
        this.portee = portee;
        this.mappeur = new PrefactureMappeur(json);
    }

    @Override
    @Transactional
    public void enregistrer(Prefacture prefacture) {
        portee.appliquer();
        entites.merge(mappeur.enregistrement(prefacture));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Prefacture> charger(PrefactureId id) {
        portee.appliquer();
        return depot.findById(id.valeur()).map(mappeur::prefacture);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Prefacture> chargerPour(LocataireId locataire, Periode periode) {
        portee.appliquer();
        return depot.findByLocataireFactureAndPeriode(locataire.valeur(), periode.valeur()).map(mappeur::prefacture);
    }

    @Override
    @Transactional(readOnly = true)
    @ReferentielBorne
    public List<PrefactureVue> parPeriode(Periode periode) {
        portee.appliquer();
        return depot.findByPeriodeOrderByCodeLocataireAsc(periode.valeur(), Limit.of(ReferentielBorne.MAXIMUM)).stream()
                .map(mappeur::vue).toList();
    }
}
