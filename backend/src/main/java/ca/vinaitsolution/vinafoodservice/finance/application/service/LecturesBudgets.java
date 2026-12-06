package ca.vinaitsolution.vinafoodservice.finance.application.service;

import ca.vinaitsolution.vinafoodservice.finance.application.port.BudgetsLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.port.EcrituresLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.port.FraicheurComptableFinance;

/**
 * Lectures des budgets (seuils, budgets de l'exercice), du journal des écritures (VF-22) et de la fraîcheur des données comptables
 * (VF-27).
 */
public record LecturesBudgets(BudgetsLecture budgets, EcrituresLecture ecritures, FraicheurComptableFinance comptables) {
}
