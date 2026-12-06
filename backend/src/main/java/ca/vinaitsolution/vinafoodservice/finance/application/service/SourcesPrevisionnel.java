package ca.vinaitsolution.vinafoodservice.finance.application.service;

import ca.vinaitsolution.vinafoodservice.finance.application.port.CoutsRecettesFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.port.MenusFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.port.PresencesFinance;

/** Sources publiées du prévisionnel hebdomadaire (VF-22, EF-53) : présences prévues, menus approuvés, coûts de revient. */
public record SourcesPrevisionnel(PresencesFinance presences, MenusFinance menus, CoutsRecettesFinance couts) {
}
