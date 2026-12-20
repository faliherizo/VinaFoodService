package ca.vinaitsolution.vinafoodservice.bdd.socle;

import ca.vinaitsolution.vinafoodservice.identite.doublure.AuthentificationAnnuaireFactice;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/**
 * L'Active Directory de l'organisme, système externe comme le système comptable : remplacé par sa doublure, dont les étapes inscrivent les
 * personnes et les groupes. Le LDAPS réel (liaison, AC, échappement des filtres) est éprouvé par {@code AuthentificationAnnuaireLdapsTest}.
 */
@TestConfiguration
public class AnnuaireDeLOrganisme {

    @Bean
    @Primary
    public AuthentificationAnnuaireFactice annuaireDeLOrganisme() {
        return new AuthentificationAnnuaireFactice();
    }
}
