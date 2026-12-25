import { useId, useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteConflitVersion } from "../../../commun/ui/composant/AlerteConflitVersion";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useDefinirRegle } from "../../application/cas-utilisation/useRegles";
import type { Accord, ReferenceMenu, ReferencesMenu, Regle, SaisieRegle, Severite, Strategie } from "../../domaine/modele/Composition";
import { libelleDe, saisieDe } from "../../domaine/regle/composition";
import { CasesReferences } from "../composant/CasesReferences";

interface Proprietes {
  readonly strategies: readonly Strategie[];
  readonly references: ReferencesMenu;
  /** Absente : création d'une règle. */
  readonly regle?: Regle | undefined;
  readonly onFermer: () => void;
}

const CHAMPS = ["strategie", "severite", "parametres.familles", "parametres.accords", "parametres.seuil", "parametres.typesRepas",
  "parametres.typesPlat", "typeSiteId"] as const;
const SEVERITES: readonly Severite[] = ["BLOQUANTE", "AVERTISSEMENT"];

function valeurs(formulaire: FormData, nom: string): readonly string[] {
  return formulaire.getAll(nom).filter((valeur) => typeof valeur === "string");
}

interface ProprietesAccords {
  readonly legende: string;
  readonly accords: readonly Accord[];
  readonly references: ReferencesMenu;
  readonly erreur: unknown;
  readonly onChanger: (accords: readonly Accord[]) => void;
}

interface ProprietesChoixFamille {
  readonly libelle: string;
  readonly familles: readonly ReferenceMenu[];
  readonly valeur: string;
  readonly onChanger: (famille: string) => void;
}

/** Famille d'un accord, parmi celles en vigueur. */
function ChoixFamille({ libelle, familles, valeur, onChanger }: ProprietesChoixFamille) {
  const { t, i18n } = useTranslation();
  const id = useId();
  return (
    <div className="champ">
      <label htmlFor={id}>{libelle}</label>
      <select id={id} value={valeur} onChange={(evenement) => onChanger(evenement.currentTarget.value)}>
        <option value="">{t("menu.regles.choisirFamille")}</option>
        {familles.map((famille) => <option key={famille.id} value={famille.id}>{libelleDe(familles, famille.id, i18n.language)}</option>)}
      </select>
    </div>
  );
}

/** Accords proscrits (EF-21) : paires de familles différentes, ajoutées et retirées par boutons. */
function SaisieAccords({ legende, accords, references, erreur, onChanger }: ProprietesAccords) {
  const { t, i18n } = useTranslation();
  const id = useId();
  const [premiere, setPremiere] = useState("");
  const [seconde, setSeconde] = useState("");
  const familles = references.familles.filter((famille) => famille.estEnVigueur);
  const nom = (famille: string) => libelleDe(references.familles, famille, i18n.language);
  const code = erreur instanceof ErreurApi ? erreur.erreurDuChamp("parametres.accords") : undefined;
  return (
    <fieldset aria-describedby={code === undefined ? undefined : `${id}-erreur`}>
      <legend>{legende}</legend>
      {code !== undefined && <p id={`${id}-erreur`} className="erreur-champ">{t(`commun.erreur.${code}`)}</p>}
      {accords.length === 0 ? <p>{t("menu.regles.aucunAccord")}</p> : (
        <ul className="composition">
          {accords.map((accord) => (
            <li key={`${accord.premiere}-${accord.seconde}`}>
              <span>{t("menu.regles.parametre.accord", { premiere: nom(accord.premiere), seconde: nom(accord.seconde) })}</span>
              <button type="button" onClick={() => onChanger(accords.filter((autre) => autre !== accord))}>
                {t("menu.regles.retirerAccord", { premiere: nom(accord.premiere), seconde: nom(accord.seconde) })}
              </button>
            </li>
          ))}
        </ul>
      )}
      <ChoixFamille libelle={t("menu.regles.premiere")} familles={familles} valeur={premiere} onChanger={setPremiere} />
      <ChoixFamille libelle={t("menu.regles.seconde")} familles={familles} valeur={seconde} onChanger={setSeconde} />
      <div className="actions">
        <button type="button" disabled={premiere === "" || seconde === ""}
          onClick={() => { onChanger([...accords, { premiere, seconde }]); setPremiere(""); setSeconde(""); }}>
          {t("menu.regles.ajouterAccord")}
        </button>
      </div>
    </fieldset>
  );
}

interface ProprietesParametres {
  readonly strategie: Strategie | undefined;
  readonly saisie: SaisieRegle;
  readonly references: ReferencesMenu;
  readonly accords: readonly Accord[];
  readonly onAccords: (accords: readonly Accord[]) => void;
  readonly erreur: unknown;
}

/** Paramètres que la stratégie lit, et eux seuls ; un paramètre exigé est annoncé dans sa légende. */
function ParametresStrategie({ strategie, saisie, references, accords, onAccords, erreur }: ProprietesParametres) {
  const { t } = useTranslation();
  if (strategie === undefined) return null;
  const lit = (parametre: Strategie["parametres"][number]) => strategie.parametres.includes(parametre);
  const exige = (parametre: Strategie["parametres"][number], libelle: string) => (strategie.parametresExiges.includes(parametre)
    ? t("menu.regles.exige", { libelle }) : libelle);
  return (
    <>
      {lit("FAMILLES") && <CasesReferences legende={exige("FAMILLES", t("menu.regles.familles"))} nom="parametres.familles"
        references={references.familles} choisies={saisie.familles} erreur={erreur} />}
      {lit("ACCORDS") && <SaisieAccords legende={exige("ACCORDS", t("menu.regles.accords"))} accords={accords} references={references} erreur={erreur} onChanger={onAccords} />}
      {lit("SEUIL") && <ChampFormulaire libelle={exige("SEUIL", t(`menu.regles.seuil.${strategie.code}`, { defaultValue: t("menu.regles.seuilGenerique") }))}
        nom="parametres.seuil" type="number" erreur={erreur} valeurInitiale={saisie.seuil}
        aide={t("menu.regles.aideSeuil", { minimum: strategie.seuilMinimum, maximum: strategie.seuilMaximum })} />}
      {lit("TYPES_REPAS") && <CasesReferences legende={exige("TYPES_REPAS", t("menu.regles.typesRepas"))} aide={t("menu.regles.aideTypesRepas")}
        nom="parametres.typesRepas" references={references.typesRepas} choisies={saisie.typesRepas} erreur={erreur} />}
      {lit("TYPES_PLAT") && <CasesReferences legende={exige("TYPES_PLAT", t("menu.regles.typesPlat"))} nom="parametres.typesPlat"
        references={references.typesPlat} choisies={saisie.typesPlat} erreur={erreur} />}
    </>
  );
}

/** Saisie lue dans le formulaire : cases cochées, seuil tel que saisi, sévérité (avertissement par défaut), activation. */
function saisieDuFormulaire(formulaire: FormData, strategie: string, accords: readonly Accord[]): SaisieRegle {
  return { strategie, familles: valeurs(formulaire, "parametres.familles"), accords, seuil: valeurDuChamp(formulaire, "parametres.seuil"),
    typesRepas: valeurs(formulaire, "parametres.typesRepas"), typesPlat: valeurs(formulaire, "parametres.typesPlat"),
    severite: valeurDuChamp(formulaire, "severite") === "BLOQUANTE" ? "BLOQUANTE" : "AVERTISSEMENT",
    estActive: formulaire.get("estActive") !== null, typeSiteId: valeurDuChamp(formulaire, "typeSiteId") };
}

interface ProprietesPortee {
  readonly saisie: SaisieRegle;
  readonly typesSite: readonly ReferenceMenu[];
  readonly erreur: unknown;
}

/**
 * Portée de la règle (VF-90, EF-20 à EF-22) : tous les sites, ou un type de site du tenant en vigueur ; un type retiré qui porte encore
 * la règle reste proposé. L'erreur du serveur est écrite sous la liste.
 */
function PorteeRegle({ saisie, typesSite, erreur }: ProprietesPortee) {
  const { t, i18n } = useTranslation();
  const id = useId();
  const code = erreur instanceof ErreurApi ? erreur.erreurDuChamp("typeSiteId") : undefined;
  const proposes = typesSite.filter((type) => type.estEnVigueur || type.id === saisie.typeSiteId);
  return (
    <div className="champ">
      <label htmlFor={id}>{t("menu.regles.portee")}</label>
      <p id={`${id}-aide`}>{t("menu.regles.aidePortee")}</p>
      <select id={id} name="typeSiteId" defaultValue={saisie.typeSiteId} aria-invalid={code !== undefined}
        aria-describedby={code === undefined ? `${id}-aide` : `${id}-aide ${id}-erreur`}>
        <option value="">{t("menu.regles.tousLesSites")}</option>
        {proposes.map((type) => <option key={type.id} value={type.id}>{libelleDe(typesSite, type.id, i18n.language)}</option>)}
      </select>
      {code !== undefined && <p id={`${id}-erreur`} className="erreur-champ">{t(`commun.erreur.${code}`)}</p>}
    </div>
  );
}

interface ProprietesStrategie {
  readonly strategies: readonly Strategie[];
  readonly code: string;
  /** Une règle enregistrée garde sa stratégie : seuls ses paramètres changent. */
  readonly estFixee: boolean;
  readonly nom: (code: string) => string;
  readonly onChanger: (code: string) => void;
}

/** Stratégie offerte par le logiciel, décrite sous la liste. */
function ChoixStrategie({ strategies, code, estFixee, nom, onChanger }: ProprietesStrategie) {
  const { t } = useTranslation();
  const id = useId();
  return (
    <div className="champ">
      <label htmlFor={id}>{t("menu.regles.strategie")}</label>
      <select id={id} value={code} disabled={estFixee} aria-describedby={`${id}-description`}
        onChange={(evenement) => onChanger(evenement.currentTarget.value)}>
        {strategies.map((offerte) => <option key={offerte.code} value={offerte.code}>{nom(offerte.code)}</option>)}
      </select>
      <p id={`${id}-description`}>{t(`menu.strategie.${code}.description`, { defaultValue: "" })}</p>
    </div>
  );
}

/** Sévérité (boutons radio) et activation de la règle. */
function SeveriteEtActivation({ saisie }: { readonly saisie: SaisieRegle }) {
  const { t } = useTranslation();
  return (
    <>
      <fieldset>
        <legend>{t("menu.regles.colonne.severite")}</legend>
        {SEVERITES.map((severite) => (
          <label key={severite} className="case">
            <input type="radio" name="severite" value={severite} defaultChecked={saisie.severite === severite} />
            {t(`menu.regles.severite.${severite}`)}
          </label>
        ))}
      </fieldset>
      <label className="case">
        <input type="checkbox" name="estActive" defaultChecked={saisie.estActive} />
        {t("menu.regles.estActive")}
      </label>
    </>
  );
}

/** Erreur hors des champs : conflit de version, plafond, refus d'accès ; une erreur de champ est écrite sous son champ. */
function ErreurRegle({ erreur, onFermer }: { readonly erreur: Error; readonly onFermer: () => void }) {
  if (erreur instanceof ErreurApi && erreur.conflit !== null) {
    return <AlerteConflitVersion conflit={erreur.conflit} enRechargement={false} onRecharger={onFermer} />;
  }
  if (erreur instanceof ErreurApi && CHAMPS.some((champ) => erreur.erreurDuChamp(champ) !== undefined)) return null;
  return <AlerteErreur erreur={erreur} />;
}

/**
 * Ajout ou modification d'une règle de composition (ADR 0119) : une stratégie offerte par le logiciel (fixée à la modification), ses
 * paramètres — données du tenant —, la sévérité et l'activation ; la modification se fait sur la version lue.
 */
export function ModaleRegle({ strategies, references, regle, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const definition = useDefinirRegle();
  const saisie = saisieDe(regle, strategies[0]?.code ?? "");
  const [code, setCode] = useState(saisie.strategie);
  const [accords, setAccords] = useState<readonly Accord[]>(saisie.accords);
  const strategie = strategies.find((candidate) => candidate.code === code);
  const enregistrer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    definition.mutate({ regle, saisie: saisieDuFormulaire(new FormData(evenement.currentTarget), code, accords) }, { onSuccess: onFermer });
  };
  const nom = (strategieCode: string) => t(`menu.strategie.${strategieCode}.nom`, { defaultValue: strategieCode });
  return (
    <ModaleDialogue titre={regle === undefined ? t("menu.regles.titreAjout") : t("menu.regles.titreModification", { nom: nom(regle.strategie) })}
      onFermer={onFermer}>
      <form onSubmit={enregistrer} noValidate>
        <ChoixStrategie strategies={strategies} code={code} estFixee={regle !== undefined} nom={nom}
          onChanger={(choisie) => { setCode(choisie); definition.reset(); }} />
        <ParametresStrategie key={code} strategie={strategie} saisie={saisie} references={references} accords={accords}
          onAccords={setAccords} erreur={definition.error} />
        <PorteeRegle saisie={saisie} typesSite={references.typesSite} erreur={definition.error} />
        <SeveriteEtActivation saisie={saisie} />
        {definition.error !== null && <ErreurRegle erreur={definition.error} onFermer={onFermer} />}
        <div className="actions">
          <button type="submit" disabled={definition.isPending || strategie === undefined}>{t("menu.regles.enregistrer")}</button>
        </div>
      </form>
    </ModaleDialogue>
  );
}
