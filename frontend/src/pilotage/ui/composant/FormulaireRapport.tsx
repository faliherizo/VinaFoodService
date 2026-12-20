import { useState, type SyntheticEvent } from "react";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import type { ParametresRapport, ReferencesPilotage } from "../../domaine/modele/Rapport";
import { axesDu, parametresDemandes } from "../../domaine/regle/rapports";
import type { FormatsRapport } from "./useFormatsRapport";

/** Sans période A, aucun rapport n'est demandé : le champ le dit, comme le ferait le serveur. */
const PERIODE_REQUISE = new ErreurApi(400, "commun.validation.invalide", [{ champ: "periodeA", code: "commun.validation.requis" }]);

interface Proprietes {
  readonly references: ReferencesPilotage;
  readonly valeurs: ParametresRapport;
  /** Erreur du dernier rapport demandé : chaque champ refusé par le serveur l'affiche sous lui-même. */
  readonly erreur: unknown;
  readonly formats: FormatsRapport;
  readonly onProduire: (parametres: ParametresRapport) => void;
}

/**
 * Paramètres du rapport (maquette 21) : rapport, périodicité, périodes A et B, consolidation, site ; « Produire le rapport ». La
 * consolidation n'offre que les axes que le rapport choisi admet (VF-51).
 */
export function FormulaireRapport({ references, valeurs, erreur, formats, onProduire }: Proprietes) {
  const { t } = formats;
  const [periodeManquante, setPeriodeManquante] = useState(false);
  const [rapport, setRapport] = useState<string>(valeurs.rapport);
  const choisirRapport = (evenement: SyntheticEvent<HTMLFormElement>) => {
    const champ = evenement.target;
    if (champ instanceof HTMLSelectElement && champ.name === "rapport") setRapport(champ.value);
  };
  const affichee = periodeManquante ? PERIODE_REQUISE : erreur;
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const saisie = new FormData(evenement.currentTarget);
    const parametres = parametresDemandes((nom) => valeurDuChamp(saisie, nom));
    setPeriodeManquante(parametres === null);
    if (parametres !== null) onProduire(parametres);
  };
  return (
    <form className="formulaire-rapport" aria-label={t("pilotage.formulaire.titre")} onSubmit={soumettre}
      onChange={choisirRapport} noValidate>
      <ChampSelection libelle={t("pilotage.formulaire.rapport")} nom="rapport" erreur={affichee} valeurInitiale={valeurs.rapport}
        options={references.rapports.map((rapport) => ({ valeur: rapport, libelle: t(`pilotage.rapport.${rapport}`) }))} />
      <ChampSelection libelle={t("pilotage.formulaire.periodicite")} nom="periodicite" erreur={affichee} valeurInitiale={valeurs.periodicite}
        options={references.periodicites.map((periodicite) => ({ valeur: periodicite, libelle: t(`pilotage.periodicite.${periodicite}`) }))} />
      <ChampFormulaire libelle={t("pilotage.formulaire.periodeA")} nom="periodeA" type="date" erreur={affichee}
        valeurInitiale={valeurs.periodeA} aide={t("pilotage.formulaire.aidePeriode")} />
      <ChampFormulaire libelle={t("pilotage.formulaire.periodeB")} nom="periodeB" type="date" erreur={affichee}
        valeurInitiale={valeurs.periodeB} aide={t("pilotage.formulaire.aidePeriodeB")} />
      <ChampSelection key={rapport} libelle={t("pilotage.formulaire.axe")} nom="axe" erreur={affichee} valeurInitiale={valeurs.axe}
        options={axesDu(references, rapport).map((axe) => ({ valeur: axe, libelle: t(`pilotage.axe.${axe}`) }))} />
      <ChampSelection libelle={t("pilotage.formulaire.site")} nom="siteId" erreur={affichee} valeurInitiale={valeurs.siteId}
        optionVide={t("pilotage.formulaire.tousLesSites")}
        options={references.sites.map((site) => ({ valeur: site.id, libelle: site.nom }))} />
      <div className="actions produire-rapport">
        <button type="submit" className="principal">{t("pilotage.formulaire.produire")}</button>
      </div>
    </form>
  );
}
