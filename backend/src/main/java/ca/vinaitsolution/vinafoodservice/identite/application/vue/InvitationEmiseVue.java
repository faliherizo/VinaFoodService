package ca.vinaitsolution.vinafoodservice.identite.application.vue;

import java.time.Instant;

/** Invitation émise : son code n'est montré qu'ici. */
public record InvitationEmiseVue(String code, Instant expireLe) {

    @Override
    public String toString() {
        return "InvitationEmiseVue[***]";
    }
}
