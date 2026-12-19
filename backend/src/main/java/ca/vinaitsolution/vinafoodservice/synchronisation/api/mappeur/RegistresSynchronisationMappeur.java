package ca.vinaitsolution.vinafoodservice.synchronisation.api.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.CongelationsHorsLigne;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.LotsHorsLigne;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.CongelationHorsLigneVue;
import ca.vinaitsolution.vinafoodservice.production.application.port.RegistresProductionHorsLigne;
import ca.vinaitsolution.vinafoodservice.production.application.vue.JourneeHorsLigneVue;
import ca.vinaitsolution.vinafoodservice.synchronisation.api.dto.CongelationPaquetReponse;
import ca.vinaitsolution.vinafoodservice.synchronisation.api.dto.CongelationSynchronisationDemande;
import ca.vinaitsolution.vinafoodservice.synchronisation.api.dto.DenreeLotPaquetReponse;
import ca.vinaitsolution.vinafoodservice.synchronisation.api.dto.DureePaquetReponse;
import ca.vinaitsolution.vinafoodservice.synchronisation.api.dto.InscriptionLotSynchronisationDemande;
import ca.vinaitsolution.vinafoodservice.synchronisation.api.dto.JourneePaquetReponse;
import ca.vinaitsolution.vinafoodservice.synchronisation.api.dto.LieuPaquetReponse;
import ca.vinaitsolution.vinafoodservice.synchronisation.api.dto.ProductionPaquetReponse;
import ca.vinaitsolution.vinafoodservice.synchronisation.api.dto.ProductionSynchronisationDemande;
import ca.vinaitsolution.vinafoodservice.synchronisation.api.dto.SortieCongelationSynchronisationDemande;
import ca.vinaitsolution.vinafoodservice.synchronisation.api.dto.SurplusCongelablePaquetReponse;
import ca.vinaitsolution.vinafoodservice.synchronisation.api.dto.SurplusCongelePaquetReponse;
import ca.vinaitsolution.vinafoodservice.synchronisation.api.dto.SurplusSynchronisationDemande;
import ca.vinaitsolution.vinafoodservice.synchronisation.api.dto.TypeRepasPaquetReponse;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.commande.SynchroniserLotCommande;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.vue.PaquetSiteVue;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Traduction des registres de la tablette (VF-40) : les références de chaque saisie sont exigées à la frontière ; les valeurs métier
 * (portions, quantités, dates, lieux) sont validées par la commande du module cible.
 */
final class RegistresSynchronisationMappeur {

    private RegistresSynchronisationMappeur() {
    }

    static Optional<SynchroniserLotCommande.Charge> production(ProductionSynchronisationDemande saisie, String champ,
                                                               ErreursValidation erreurs) {
        if (saisie == null || absente(saisie.siteId(), saisie.jour(), saisie.typeRepasId(), saisie.recetteId())) {
            return refusee(champ, erreurs);
        }
        return Optional.of(new SynchroniserLotCommande.ProductionRepas(new RegistresProductionHorsLigne.Production(
                new RegistresProductionHorsLigne.Repas(saisie.siteId(), saisie.jour(), saisie.typeRepasId()), saisie.recetteId(),
                new RegistresProductionHorsLigne.Portions(saisie.planifiee(), Optional.ofNullable(saisie.produite()),
                        Optional.ofNullable(saisie.servie()), Optional.ofNullable(saisie.motifEcart())),
                Optional.ofNullable(saisie.luLe()))));
    }

    static Optional<SynchroniserLotCommande.Charge> surplus(SurplusSynchronisationDemande saisie, String champ, ErreursValidation erreurs) {
        if (saisie == null || absente(saisie.siteId(), saisie.jour(), saisie.typeRepasId(), saisie.recetteId())) {
            return refusee(champ, erreurs);
        }
        return Optional.of(new SynchroniserLotCommande.SurplusRepas(new RegistresProductionHorsLigne.Surplus(
                new RegistresProductionHorsLigne.Repas(saisie.siteId(), saisie.jour(), saisie.typeRepasId()), saisie.recetteId(),
                saisie.portions(), new RegistresProductionHorsLigne.Conservation(Optional.ofNullable(saisie.lieuId()),
                Optional.ofNullable(saisie.utiliserAuPlusTard())))));
    }

    static Optional<SynchroniserLotCommande.Charge> congelation(CongelationSynchronisationDemande saisie, String champ,
                                                                ErreursValidation erreurs) {
        if (saisie == null || absente(saisie.siteId(), saisie.surplusId())) {
            return refusee(champ, erreurs);
        }
        return Optional.of(new SynchroniserLotCommande.CongelationSurplus(new CongelationsHorsLigne.Congelation(saisie.siteId(),
                saisie.surplusId(), Optional.ofNullable(saisie.portions()), new CongelationsHorsLigne.Rangement(
                Optional.ofNullable(saisie.congeleLe()), Optional.ofNullable(saisie.dureeId()), Optional.ofNullable(saisie.lieuId()),
                Optional.ofNullable(saisie.precision())))));
    }

    static Optional<SynchroniserLotCommande.Charge> sortie(SortieCongelationSynchronisationDemande saisie, String champ,
                                                           ErreursValidation erreurs) {
        if (saisie == null || absente(saisie.congelationId())) {
            return refusee(champ, erreurs);
        }
        return Optional.of(new SynchroniserLotCommande.SortieCongelation(new CongelationsHorsLigne.Sortie(saisie.congelationId(),
                Optional.ofNullable(saisie.portions()), Optional.ofNullable(saisie.luLe()))));
    }

    static Optional<SynchroniserLotCommande.Charge> lot(InscriptionLotSynchronisationDemande saisie, String champ,
                                                        ErreursValidation erreurs) {
        if (saisie == null || absente(saisie.siteId(), saisie.denreeId())) {
            return refusee(champ, erreurs);
        }
        return Optional.of(new SynchroniserLotCommande.InscriptionLot(new LotsHorsLigne.Lot(saisie.siteId(), saisie.denreeId(),
                new LotsHorsLigne.Quantite(Optional.ofNullable(saisie.quantite()), Optional.ofNullable(saisie.uniteId())),
                new LotsHorsLigne.Caracteristiques(Optional.ofNullable(saisie.peremption()), Optional.ofNullable(saisie.numero()),
                        Optional.ofNullable(saisie.lieuId())))));
    }

    private static boolean absente(Object... references) {
        return Stream.of(references).anyMatch(reference -> reference == null);
    }

    private static Optional<SynchroniserLotCommande.Charge> refusee(String champ, ErreursValidation erreurs) {
        erreurs.ajouter(champ, SynchronisationMappeur.REFERENCE_REQUISE);
        return Optional.empty();
    }

    static List<LieuPaquetReponse> lieux(PaquetSiteVue.Registres registres) {
        return registres.lieux().stream().map(lieu -> new LieuPaquetReponse(lieu.id(), lieu.code(), lieu.nom())).toList();
    }

    static JourneePaquetReponse journee(JourneeHorsLigneVue journee) {
        return new JourneePaquetReponse(journee.jour(), journee.typesRepas().stream()
                .map(type -> new TypeRepasPaquetReponse(type.id(), type.code(), type.libelles())).toList(),
                journee.productions().stream().map(production -> new ProductionPaquetReponse(production.typeRepasId(),
                        production.recetteId(), production.nomMets(), production.portions().planifiee(),
                        production.portions().produite().orElse(null), production.portions().servie().orElse(null),
                        production.saisieLe())).toList(), journee.seuilEcartPourcentage());
    }

    static CongelationPaquetReponse congelation(CongelationHorsLigneVue registre) {
        return new CongelationPaquetReponse(registre.durees().stream().map(duree -> new DureePaquetReponse(duree.id(), duree.code())).toList(),
                registre.congelables().stream().map(surplus -> new SurplusCongelablePaquetReponse(surplus.surplusId(), surplus.nomMets(),
                        surplus.jour(), surplus.portions())).toList(),
                registre.auCongelateur().stream().map(congele -> new SurplusCongelePaquetReponse(congele.congelationId(), congele.nom(),
                        congele.restantes(), congele.utiliserAuPlusTard(), congele.nomLieu())).toList());
    }

    static Optional<List<DenreeLotPaquetReponse>> denrees(PaquetSiteVue.Registres registres) {
        return registres.lots().map(denrees -> denrees.stream().map(denree -> new DenreeLotPaquetReponse(denree.denreeId(), denree.nom(),
                denree.uniteId())).toList());
    }
}
