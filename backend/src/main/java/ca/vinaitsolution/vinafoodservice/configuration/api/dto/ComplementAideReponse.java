package ca.vinaitsolution.vinafoodservice.configuration.api.dto;

import java.util.List;
import java.util.Map;

/** Complément d'aide d'un écran, propre au tenant (MT-11). */
public record ComplementAideReponse(String cle, Map<String, List<BlocAideReponse>> blocs) {
}
