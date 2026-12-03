import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import type { Offre, TarifSaisi } from "../../domaine/modele/Locataire";
import { montantSaisi } from "../../domaine/regle/offres";

interface Proprietes {
  readonly offre: Offre;
  readonly erreur: unknown;
  readonly enCours: boolean;
  readonly onEnregistrer: (tarif: TarifSaisi) => void;
  readonly onFermer: () => void;
}

/** Tarif d'une offre (MT-10 c, règle 1, UI-57) : abonnement, licence en sus et prix de chaque module optionnel, en dollars. */
export function ModaleTarif({ offre, erreur, enCours, onEnregistrer, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const enregistrer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    onEnregistrer({ abonnement: montantSaisi(valeurDuChamp(donnees, "abonnement")), licenceEnSus: montantSaisi(valeurDuChamp(donnees, "licenceEnSus")),
      modules: Object.fromEntries(offre.modulesOptionnels.map((code) => [code, montantSaisi(valeurDuChamp(donnees, `module-${code}`))])) });
  };
  return (
    <ModaleDialogue titre={t("plateforme.tarif.titreNomme", { nom: offre.nom })} onFermer={onFermer}>
      {erreur !== null && <AlerteErreur erreur={erreur} />}
      <form onSubmit={enregistrer} noValidate>
        <ChampFormulaire libelle={t("plateforme.tarif.abonnement")} nom="abonnement" erreur={erreur} aide={t("plateforme.tarif.aideMontant")}
          valeurInitiale={String(offre.tarif.abonnement)} />
        <ChampFormulaire libelle={t("plateforme.tarif.licenceEnSus")} nom="licenceEnSus" erreur={erreur} valeurInitiale={String(offre.tarif.licenceEnSus)} />
        {offre.modulesOptionnels.map((code) => (
          <ChampFormulaire key={code} nom={`module-${code}`} erreur={erreur} valeurInitiale={String(offre.tarif.modules[code] ?? 0)}
            libelle={t("plateforme.tarif.prixModule", { module: t(`plateforme.module.${code}`, { defaultValue: code }) })} />
        ))}
        <div className="actions">
          <button type="submit" className="principal" disabled={enCours}>{t("plateforme.tarif.enregistrer")}</button>
          <button type="button" onClick={onFermer}>{t("commun.annuler")}</button>
        </div>
      </form>
    </ModaleDialogue>
  );
}
