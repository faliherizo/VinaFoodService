package ca.vinaitsolution.vinafoodservice.configuration.api.dto;

import java.util.List;
import java.util.Map;

/** Complément d'aide d'un écran : blocs par langue (fr-CA requis, en-CA facultatif). */
public record ComplementAideDemande(Map<String, List<BlocAideDemande>> blocs) {
}
