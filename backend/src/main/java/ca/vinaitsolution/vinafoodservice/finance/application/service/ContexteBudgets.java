package ca.vinaitsolution.vinafoodservice.finance.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;

/** Portée des budgets et horloge, partagées par les gestionnaires de lecture des budgets (VF-22). */
public record ContexteBudgets(PorteeBudgets portee, Horloge horloge) {
}
