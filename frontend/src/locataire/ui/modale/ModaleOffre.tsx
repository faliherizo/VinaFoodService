import { useId, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import type { ModulePlateforme, NouvelleOffre, Offre } from "../../domaine/modele/Locataire";
import { entierSaisi, modulesPlaces, placeDansOffre } from "../../domaine/regle/offres";

interface Proprietes {
  /** Offre modifiée ; `null` : création (le code n'est saisi qu'à la création). */
  readonly offre: Offre | null;
  readonly modules: readonly ModulePlateforme[];
  readonly erreur: unknown;
  readonly enCours: boolean;
  readonly onEnregistrer: (offre: NouvelleOffre) => void;
  readonly onFermer: () => void;
}

const PLACES = ["aucune", "inclus", "optionnel"] as const;

/** Choix des modules de l'offre : une liste par module hors socle ; erreurs de composition reliées au groupe. */
function ChoixModules({ offre, modules, codes }: { readonly offre: Offre | null; readonly modules: readonly ModulePlateforme[];
  readonly codes: readonly string[] }) {
  const { t } = useTranslation();
  const id = useId();
  return (
    <fieldset className="champ-formulaire" aria-describedby={codes.length === 0 ? `${id}-aide` : `${id}-aide ${id}-erreur`}>
      <legend>{t("plateforme.offres.composition")}</legend>
      <p id={`${id}-aide`}>{t("plateforme.offres.aideComposition")}</p>
      {modules.map((module) => (
        <div key={module.code} className="champ">
          <label htmlFor={`${id}-${module.code}`}>{t(`plateforme.module.${module.code}`, { defaultValue: module.code })}</label>
          <select id={`${id}-${module.code}`} name={`place-${module.code}`} defaultValue={placeDansOffre(offre, module.code)}>
            {PLACES.map((place) => <option key={place} value={place}>{t(`plateforme.offres.place.${place}`)}</option>)}
          </select>
        </div>
      ))}
      {codes.length > 0 && <div id={`${id}-erreur`}>{codes.map((code) => <p key={code} className="erreur-champ">{t(`commun.erreur.${code}`)}</p>)}</div>}
    </fieldset>
  );
}

/** Valeurs affichées à l'ouverture : celles de l'offre modifiée, vides à la création. */
function valeursInitiales(offre: Offre | null): { readonly nom: string; readonly licences: string; readonly plafond: string } {
  if (offre === null) return { nom: "", licences: "", plafond: "" };
  return { nom: offre.nom, licences: String(offre.licencesIncluses), plafond: offre.plafondLicences === null ? "" : String(offre.plafondLicences) };
}

/** Saisie du formulaire → offre ; le code d'une offre existante ne change pas. */
function saisie(donnees: FormData, offre: Offre | null, modules: readonly ModulePlateforme[]): NouvelleOffre {
  const choix = new Map(modules.map((module) => [module.code, valeurDuChamp(donnees, `place-${module.code}`)]));
  return { code: offre?.code ?? valeurDuChamp(donnees, "code"), nom: valeurDuChamp(donnees, "nom"),
    modulesInclus: modulesPlaces(choix, "inclus"), modulesOptionnels: modulesPlaces(choix, "optionnel"),
    licencesIncluses: entierSaisi(valeurDuChamp(donnees, "licencesIncluses")), plafondLicences: entierSaisi(valeurDuChamp(donnees, "plafondLicences")) };
}

/**
 * Offre du catalogue (MT-10 b, règle 2, UI-55) : nom, licences, et pour chaque module hors socle sa place dans l'offre. Le serveur
 * refuse, chacun sur son champ, un module requis absent, un plafond inférieur aux licences incluses ou un code déjà pris.
 */
export function ModaleOffre({ offre, modules, erreur, enCours, onEnregistrer, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const codes = erreur instanceof ErreurApi ? [erreur.erreurDuChamp("modulesInclus"), erreur.erreurDuChamp("modulesOptionnels")]
    .filter((code) => code !== undefined) : [];
  const modulables = modules.filter((module) => !module.estSocle);
  const initiales = valeursInitiales(offre);
  const enregistrer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    onEnregistrer(saisie(new FormData(evenement.currentTarget), offre, modulables));
  };
  return (
    <ModaleDialogue titre={offre === null ? t("plateforme.offres.nouvelle") : t("plateforme.offres.modifierNommee", { nom: offre.nom })} onFermer={onFermer}>
      {erreur !== null && <AlerteErreur erreur={erreur} />}
      <form onSubmit={enregistrer} noValidate>
        {offre === null && <ChampFormulaire libelle={t("plateforme.offres.code")} nom="code" erreur={erreur} aide={t("plateforme.offres.aideCode")} />}
        <ChampFormulaire libelle={t("plateforme.offres.nom")} nom="nom" erreur={erreur} valeurInitiale={initiales.nom} />
        <ChampFormulaire libelle={t("plateforme.offres.licencesIncluses")} nom="licencesIncluses" type="number" erreur={erreur}
          valeurInitiale={initiales.licences} />
        <ChampFormulaire libelle={t("plateforme.offres.plafond")} nom="plafondLicences" type="number" erreur={erreur}
          aide={t("plateforme.offres.aidePlafond")} valeurInitiale={initiales.plafond} />
        <ChoixModules offre={offre} modules={modulables} codes={codes} />
        <div className="actions">
          <button type="submit" className="principal" disabled={enCours}>{t("plateforme.offres.enregistrer")}</button>
          <button type="button" onClick={onFermer}>{t("commun.annuler")}</button>
        </div>
      </form>
    </ModaleDialogue>
  );
}
