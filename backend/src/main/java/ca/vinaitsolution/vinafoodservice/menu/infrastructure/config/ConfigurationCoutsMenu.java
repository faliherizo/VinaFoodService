package ca.vinaitsolution.vinafoodservice.menu.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.gestionnaire.RemplacerParametresCoutGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.port.CoutsMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.port.MetsMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.port.ParametresCoutLecture;
import ca.vinaitsolution.vinafoodservice.menu.application.port.VariantesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.CoutPrevisionnelGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.LireParametresCoutGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.VariantesMetsGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.service.AccesLectureCycle;
import ca.vinaitsolution.vinafoodservice.menu.application.service.PopularitesDuCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueCoutConvivePartsEgales;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueCoutConvivePopularite;
import ca.vinaitsolution.vinafoodservice.menu.domaine.port.ParametresCoutRepository;
import ca.vinaitsolution.vinafoodservice.menu.domaine.service.RegistreCoutConvive;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/** Coûts des menus (VF-89, ADR 0204) : stratégies du coût par convive, paramètres du tenant, coût prévisionnel, variantes servables. */
@Configuration
public class ConfigurationCoutsMenu {

    /** Stratégies du coût par convive offertes par le logiciel (ADR 0121, 0204) : en offrir une nouvelle, c'est l'ajouter ici. */
    @Bean
    RegistreCoutConvive registreCoutConvive() {
        return new RegistreCoutConvive(List.of(new PolitiqueCoutConvivePartsEgales(), new PolitiqueCoutConvivePopularite()));
    }

    @Bean
    CoutPrevisionnelGestionnaire.Sources sourcesCoutPrevisionnel(CoutsMenu couts, MetsMenu mets, PopularitesDuCycle popularites) {
        return new CoutPrevisionnelGestionnaire.Sources(couts, mets, popularites);
    }

    @Bean
    CoutPrevisionnelGestionnaire.Strategies strategiesCoutPrevisionnel(ParametresCoutLecture parametres, RegistreCoutConvive registre) {
        return new CoutPrevisionnelGestionnaire.Strategies(parametres, registre);
    }

    @Bean
    CoutPrevisionnelGestionnaire coutPrevisionnelGestionnaire(AccesLectureCycle acces, CoutPrevisionnelGestionnaire.Sources sources,
                                                              CoutPrevisionnelGestionnaire.Strategies strategies, Horloge horloge) {
        return new CoutPrevisionnelGestionnaire(acces, sources, strategies, horloge);
    }

    @Bean
    LireParametresCoutGestionnaire lireParametresCoutGestionnaire(ParametresCoutLecture parametres, RegistreCoutConvive registre) {
        return new LireParametresCoutGestionnaire(parametres, registre);
    }

    @Bean
    RemplacerParametresCoutGestionnaire remplacerParametresCoutGestionnaire(ParametresCoutRepository parametres,
                                                                            RegistreCoutConvive registre, PorteeUtilisateur portee,
                                                                            Horloge horloge) {
        return new RemplacerParametresCoutGestionnaire(parametres, registre, new RemplacerParametresCoutGestionnaire.Services(portee, horloge));
    }

    @Bean
    VariantesMetsGestionnaire variantesMetsGestionnaire(VariantesMenu variantes) {
        return new VariantesMetsGestionnaire(variantes);
    }
}
