package ca.vinaitsolution.vinafoodservice.integration.application.vue;

import java.util.List;

/** Hôtes autorisés du tenant, triés, et leur version (0 : jamais définis). */
public record HotesAutorisesVue(List<String> hotes, long version) {

    public HotesAutorisesVue {
        hotes = List.copyOf(hotes);
    }
}
