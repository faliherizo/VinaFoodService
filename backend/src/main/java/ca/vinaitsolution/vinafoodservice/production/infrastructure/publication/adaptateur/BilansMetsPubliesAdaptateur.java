package ca.vinaitsolution.vinafoodservice.production.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.production.application.port.BilansMetsPublies;
import ca.vinaitsolution.vinafoodservice.production.application.vue.BilanMetsPublieVue;
import ca.vinaitsolution.vinafoodservice.production.infrastructure.persistance.depot.ProductionDepot;
import ca.vinaitsolution.vinafoodservice.production.infrastructure.persistance.enregistrement.BilanMetsEnregistrement;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Implémente le port publié : une requête en HQL (ADR 0189) lit, pour chaque mets produit, ses portions produites et
 * servies, la somme de ses surplus et celle de ses pertes en vigueur (une perte corrigée est remplacée par sa correction) ; la RLS
 * isole le tenant, la requête le filtre aussi.
 */
@Component
public class BilansMetsPubliesAdaptateur implements BilansMetsPublies {

    private final ProductionDepot depot;
    private final PorteeLocataire portee;

    public BilansMetsPubliesAdaptateur(ProductionDepot depot, PorteeLocataire portee) {
        this.depot = depot;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    @LectureComposeeBornee(borne = "≤ 200 sites, ≤ 31 jours ; ≤ 200 000 bilans de mets")
    public Map<UUID, List<BilanMetsPublieVue>> bilans(LocataireId locataire, Demande demande) {
        if (demande.sites().isEmpty()) {
            return Map.of();
        }
        portee.appliquer(locataire);
        List<BilanMetsEnregistrement> lus = depot.bilans(locataire.valeur(), demande, Limit.of(LIGNES_MAX + 1));
        if (lus.size() > LIGNES_MAX) {
            throw new IllegalArgumentException("au plus " + LIGNES_MAX + " bilans de mets par lecture");
        }
        return lus.stream().collect(Collectors.groupingBy(BilanMetsEnregistrement::siteId, LinkedHashMap::new,
                Collectors.mapping(BilansMetsPubliesAdaptateur::vue, Collectors.toList())));
    }

    private static BilanMetsPublieVue vue(BilanMetsEnregistrement lu) {
        return new BilanMetsPublieVue(lu.jour(), lu.typeRepasId(), lu.recetteId(), lu.nomMets(), new BilanMetsPublieVue.Portions(
                lu.produite(), zeroSiAbsent(lu.servie()), zeroSiAbsent(lu.surplus()), zeroSiAbsent(lu.perdues())));
    }

    private static BigDecimal zeroSiAbsent(BigDecimal portions) {
        return Objects.requireNonNullElse(portions, BigDecimal.ZERO);
    }
}
