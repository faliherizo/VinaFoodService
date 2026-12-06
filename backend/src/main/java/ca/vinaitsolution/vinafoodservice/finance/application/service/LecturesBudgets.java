package ca.vinaitsolution.vinafoodservice.finance.application.service;

import ca.vinaitsolution.vinafoodservice.finance.application.port.BudgetsLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.port.EcrituresLecture;

/** Lectures des budgets (seuils, budgets de l'exercice) et du journal des écritures (VF-22). */
public record LecturesBudgets(BudgetsLecture budgets, EcrituresLecture ecritures) {
}
