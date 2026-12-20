package ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.inventaire.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.port.SortiesTraiteurPubliees;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.SortiesInventaireTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.DemandeId;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.SiteId;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/** Valeur des sorties d'une demande servie, lue par le port publié de l'inventaire (ADR 0176) ; l'inventaire n'est jamais lu en direct. */
@Component
public class SortiesInventaireTraiteurAdaptateur implements SortiesInventaireTraiteur {

    private final SortiesTraiteurPubliees sorties;

    public SortiesInventaireTraiteurAdaptateur(SortiesTraiteurPubliees sorties) {
        this.sorties = sorties;
    }

    @Override
    public BigDecimal valeur(LocataireId locataire, SiteId site, DemandeId demande, int articles) {
        return sorties.valeur(locataire, new SortiesTraiteurPubliees.ServiceServi(site.valeur(), demande.valeur(), articles));
    }
}
