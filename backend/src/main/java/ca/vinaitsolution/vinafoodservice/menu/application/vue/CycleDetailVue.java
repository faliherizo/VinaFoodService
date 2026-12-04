package ca.vinaitsolution.vinafoodservice.menu.application.vue;

import java.util.List;

/** Cycle et ses journées d'exception, par jour du cycle. */
public record CycleDetailVue(CycleVue cycle, List<JourneeExceptionVue> exceptions) {

    public CycleDetailVue {
        exceptions = List.copyOf(exceptions);
    }
}
