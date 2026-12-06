package ca.vinaitsolution.vinafoodservice.production.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.production.application.commande.gestionnaire.CorrigerPerteGestionnaire;
import ca.vinaitsolution.vinafoodservice.production.application.commande.gestionnaire.EnregistrerPerteGestionnaire;
import ca.vinaitsolution.vinafoodservice.production.application.commande.gestionnaire.EnregistrerProductionGestionnaire;
import ca.vinaitsolution.vinafoodservice.production.application.commande.gestionnaire.EnregistrerSurplusGestionnaire;
import ca.vinaitsolution.vinafoodservice.production.application.port.ReferencesProduction;
import ca.vinaitsolution.vinafoodservice.production.application.service.EnvironnementProduction;
import ca.vinaitsolution.vinafoodservice.production.application.service.EvaluationPerte;
import ca.vinaitsolution.vinafoodservice.production.application.service.PublicationPerte;
import ca.vinaitsolution.vinafoodservice.production.application.service.SiteLisible;
import ca.vinaitsolution.vinafoodservice.production.application.service.VerificationsProduction;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Banc d'essai du module production : un tenant, un site ouvert (le camp) avec sa chambre froide, un type de repas (dîner), une
 * catégorie et une cause de perte en vigueur, deux mets du bottin ; aujourd'hui = {@link ProductionFabrique#JOUR}. La portée de
 * l'utilisateur couvre tout le tenant, sauf restriction posée par le test.
 */
public final class BancProduction {

    public final LocataireId locataire = new LocataireId(UUID.randomUUID());
    public final HorlogeReglable horloge = new HorlogeReglable(ProductionFabrique.INSTANT);
    public final RegistresProductionMemoire registres = new RegistresProductionMemoire();
    public final SourcesProductionFixes sources = new SourcesProductionFixes();
    public final List<EvenementDomaine> publies = new ArrayList<>();
    /** Sites autorisés par permission ; une permission absente vaut sur tout le tenant. */
    public final Map<String, Set<UUID>> restrictions = new HashMap<>();
    public final PorteeUtilisateur portee = permission -> Optional.ofNullable(restrictions.get(permission));
    public final EnvironnementProduction environnement = new EnvironnementProduction(horloge, UUID::randomUUID, publies::add);
    public final VerificationsProduction verifications = new VerificationsProduction(sources, sources, portee);
    public final SiteLisible siteLisible = new SiteLisible(portee, sources);
    public final SiteId camp = sources.ouvrir();
    public final UUID chambreFroide = sources.ranger(camp, "Chambre froide");
    public final UUID diner = sources.designer(ReferencesProduction.ROLE_REPAS, "DINER", true);
    public final UUID retours = sources.designer(ReferencesProduction.ROLE_CATEGORIES, "RETOURS_CABARETS", true);
    public final UUID refus = sources.designer(ReferencesProduction.ROLE_CAUSES, "REFUS_USAGERS", true);
    public final RecetteId poulet = sources.inscrireMets("Poulet à la crème");
    public final RecetteId pouding = sources.inscrireMets("Pouding aux biscuits");

    public EnregistrerProductionGestionnaire production() {
        return new EnregistrerProductionGestionnaire(new EnregistrerProductionGestionnaire.Depots(registres, registres), verifications,
                sources, environnement);
    }

    public EnregistrerSurplusGestionnaire surplus() {
        return new EnregistrerSurplusGestionnaire(new EnregistrerSurplusGestionnaire.Depots(registres, registres, registres),
                verifications, new EnregistrerSurplusGestionnaire.Sources(sources, sources), environnement);
    }

    public EnregistrerPerteGestionnaire perte() {
        return new EnregistrerPerteGestionnaire(registres, verifications,
                new EnregistrerPerteGestionnaire.Sources(sources, sources, sources), services());
    }

    public CorrigerPerteGestionnaire correction() {
        return new CorrigerPerteGestionnaire(registres, verifications, services());
    }

    private EnregistrerPerteGestionnaire.Services services() {
        return new EnregistrerPerteGestionnaire.Services(new EvaluationPerte(registres, sources), new PublicationPerte(publies::add),
                environnement);
    }
}
