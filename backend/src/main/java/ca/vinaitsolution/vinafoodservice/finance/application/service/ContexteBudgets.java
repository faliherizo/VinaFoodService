package ca.vinaitsolution.vinafoodservice.finance.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;

/** Portée des budgets, horloge et devise de tenue (ADR 0172), partagées par les gestionnaires de lecture des budgets (VF-22). */
public record ContexteBudgets(PorteeBudgets portee, Horloge horloge, DeviseTenue tenue) {
}
