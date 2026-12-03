import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import type { NouvelleTaxe, Taxe } from "../../domaine/modele/Locataire";
import { entierSaisi, montantSaisi } from "../../domaine/regle/offres";

interface Proprietes {
  /** Taxe modifiée ; `null` : création (le code n'est saisi qu'à la création). */
  readonly taxe: Taxe | null;
  readonly erreur: unknown;
  readonly enCours: boolean;
  readonly onEnregistrer: (taxe: NouvelleTaxe) => void;
  readonly onFermer: () => void;
}

/** Taxe de la plateforme (MT-10 c, règle 2, UI-58) : libellé imprimé, taux en pour cent, rang d'application, active ou non. */
export function ModaleTaxe({ taxe, erreur, enCours, onEnregistrer, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const enregistrer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    onEnregistrer({ code: taxe?.code ?? valeurDuChamp(donnees, "code"), libelle: valeurDuChamp(donnees, "libelle"),
      taux: montantSaisi(valeurDuChamp(donnees, "taux")), ordre: entierSaisi(valeurDuChamp(donnees, "ordre")), estActive: donnees.get("estActive") !== null });
  };
  return (
    <ModaleDialogue titre={taxe === null ? t("plateforme.taxes.nouvelle") : t("plateforme.taxes.modifierNommee", { code: taxe.code })} onFermer={onFermer}>
      {erreur !== null && <AlerteErreur erreur={erreur} />}
      <form onSubmit={enregistrer} noValidate>
        {taxe === null && <ChampFormulaire libelle={t("plateforme.taxes.code")} nom="code" erreur={erreur} aide={t("plateforme.taxes.aideCode")} />}
        <ChampFormulaire libelle={t("plateforme.taxes.libelle")} nom="libelle" erreur={erreur} valeurInitiale={taxe?.libelle ?? ""} />
        <ChampFormulaire libelle={t("plateforme.taxes.taux")} nom="taux" erreur={erreur} aide={t("plateforme.taxes.aideTaux")}
          valeurInitiale={taxe === null ? "" : String(taxe.taux)} />
        <ChampFormulaire libelle={t("plateforme.taxes.ordre")} nom="ordre" type="number" erreur={erreur} valeurInitiale={taxe === null ? "" : String(taxe.ordre)} />
        <label className="case"><input type="checkbox" name="estActive" defaultChecked={taxe?.estActive ?? true} />{t("plateforme.taxes.active")}</label>
        <div className="actions">
          <button type="submit" className="principal" disabled={enCours}>{t("plateforme.taxes.enregistrer")}</button>
          <button type="button" onClick={onFermer}>{t("commun.annuler")}</button>
        </div>
      </form>
    </ModaleDialogue>
  );
}
