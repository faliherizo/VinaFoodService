import { useId, useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire } from "../../../commun/ui/composant/ChampFormulaire";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { useDeposerLot } from "../../application/cas-utilisation/useReprise";
import type { LotReprise, NouveauLot, TypeReprise } from "../../domaine/modele/Reprise";
import { estTropVolumineux, numeroLot, proposeActivation, proposeDateOuverture } from "../../domaine/regle/reprise";

const TROP_VOLUMINEUX = "integration.fichier.trop-volumineux";
const DATE_ILLISIBLE = "commun.validation.format-invalide";

interface Proprietes {
  readonly types: readonly TypeReprise[];
  /** Ouvre le rapport du lot qui vient d'être validé. */
  readonly onConsulter: (lot: LotReprise) => void;
}

/** Fichier choisi, lu sur le champ lui-même ; aucun : un contenu vide, que le serveur refuse en nommant le champ « fichier ». */
function fichierDe(formulaire: HTMLFormElement): Blob {
  const champ = formulaire.elements.namedItem("fichier") as HTMLInputElement;
  return champ.files?.item(0) ?? new Blob([]);
}

/** Refus prononcé avant l'envoi, sur son champ, sous la forme de ceux du serveur. */
function refusLocal(champ: string, code: string): ErreurApi {
  return new ErreurApi(400, "commun.validation.invalide", [{ champ, code }]);
}

/**
 * Fichier trop lourd, ou date commencée et incomplète : le navigateur la rend vide, elle passerait pour « non saisie » et
 * l'ouverture serait datée du jour de l'application à l'insu de la personne.
 */
function verifier(formulaire: HTMLFormElement, fichier: Blob): ErreurApi | null {
  if (estTropVolumineux(fichier)) return refusLocal("fichier", TROP_VOLUMINEUX);
  const date = formulaire.elements.namedItem("dateOuverture") as HTMLInputElement | null;
  return date?.validity.badInput === true ? refusLocal("dateOuverture", DATE_ILLISIBLE) : null;
}

/** Dépôt lu sur le formulaire : une option absente de l'écran (type qui ne la propose pas) n'est pas demandée. */
function depotDe(formulaire: HTMLFormElement, type: string, fichier: Blob): NouveauLot {
  const activer = (formulaire.elements.namedItem("activer") as HTMLInputElement | null)?.checked === true;
  const dateOuverture = (formulaire.elements.namedItem("dateOuverture") as HTMLInputElement | null)?.value ?? "";
  return { type, activer: proposeActivation(type) && activer, dateOuverture, fichier };
}

/** Message d'un champ : refus local ou erreur du serveur sur ce champ. */
function codeDuChamp(erreur: unknown, champ: string): string | undefined {
  return erreur instanceof ErreurApi ? erreur.erreurDuChamp(champ) : undefined;
}

interface ProprietesChamp {
  readonly code: string | undefined;
}

/** Champ fichier libellé, borne rappelée ; le refus (taille, encodage, en-tête…) est affiché et relié au champ. */
function ChampFichier({ code }: ProprietesChamp) {
  const { t } = useTranslation();
  const id = useId();
  return (
    <div className="champ">
      <label htmlFor={id}>{t("integration.reprise.depot.fichier")}</label>
      <p id={`${id}-aide`}>{t("integration.reprise.depot.aideFichier")}</p>
      <input id={id} name="fichier" type="file" accept=".csv,text/csv" aria-invalid={code !== undefined}
        aria-describedby={code === undefined ? `${id}-aide` : `${id}-aide ${id}-erreur`} />
      {code !== undefined && <p id={`${id}-erreur`} className="erreur-champ">{t(`commun.erreur.${code}`)}</p>}
    </div>
  );
}

interface ProprietesType extends ProprietesChamp {
  readonly types: readonly TypeReprise[];
  readonly valeur: string;
  readonly onChanger: (type: string) => void;
}

function ChampType({ types, valeur, onChanger, code }: ProprietesType) {
  const { t } = useTranslation();
  const id = useId();
  return (
    <div className="champ">
      <label htmlFor={id}>{t("integration.reprise.depot.type")}</label>
      <select id={id} name="type" value={valeur} onChange={(evenement) => onChanger(evenement.target.value)}
        aria-invalid={code !== undefined} aria-describedby={code === undefined ? undefined : `${id}-erreur`}>
        <option value="">{t("integration.reprise.depot.choisir")}</option>
        {types.map((type) => (
          <option key={type.type} value={type.type}>{t(`integration.reprise.types.${type.type}`, { defaultValue: type.type })}</option>
        ))}
      </select>
      {code !== undefined && <p id={`${id}-erreur`} className="erreur-champ">{t(`commun.erreur.${code}`)}</p>}
    </div>
  );
}

/** Verdict du lot validé, annoncé : compteurs de lignes et état, et l'accès à son rapport. */
function Verdict({ lot, onConsulter }: { readonly lot: LotReprise; readonly onConsulter: (lot: LotReprise) => void }) {
  const { t } = useTranslation();
  return (
    <>
      <p>{t("integration.reprise.depot.resultat", { numero: numeroLot(lot.numero), etat: t(`integration.reprise.etat.${lot.etat}`),
        total: lot.lignes.total, aAppliquer: lot.lignes.aAppliquer, inchangees: lot.lignes.inchangees, rejetees: lot.lignes.rejetees })}</p>
      <button type="button" onClick={() => onConsulter(lot)}>
        {t("integration.reprise.lots.rapportDu", { numero: numeroLot(lot.numero) })}
      </button>
    </>
  );
}

/** Date d'ouverture facultative d'un type daté (VF-64). */
function ChampDateOuverture({ erreur }: { readonly erreur: unknown }) {
  const { t } = useTranslation();
  return (
    <ChampFormulaire libelle={t("integration.reprise.depot.dateOuverture")} aide={t("integration.reprise.depot.aideDateOuverture")}
      nom="dateOuverture" type="date" erreur={erreur} />
  );
}

/**
 * Carte « Nouveau lot de reprise » (VF-29, EF-59) : type de données, fichier CSV du gabarit, pour les recettes leur
 * activation et, pour un type daté, la date d'ouverture (VF-64) ; le lot est validé ligne par ligne sans rien écrire. Un fichier de plus de 1 Mio n'est pas envoyé.
 */
export function CarteNouveauLot({ types, onConsulter }: Proprietes) {
  const { t } = useTranslation();
  const depot = useDeposerLot();
  const [type, setType] = useState("");
  const [refus, setRefus] = useState<ErreurApi | null>(null);
  const erreur = refus ?? depot.error;
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const formulaire = evenement.currentTarget;
    const fichier = fichierDe(formulaire);
    const refuse = verifier(formulaire, fichier);
    setRefus(refuse);
    if (refuse === null) depot.mutate(depotDe(formulaire, type, fichier));
    else depot.reset();
  };
  return (
    <section aria-labelledby="titre-nouveau-lot" className="carte-chargement">
      <h2 id="titre-nouveau-lot">{t("integration.reprise.depot.titre")}</h2>
      <p>{t("integration.reprise.depot.explication")}</p>
      {depot.isError && <AlerteErreur erreur={depot.error} />}
      <form onSubmit={soumettre} noValidate>
        <ChampType types={types} valeur={type} onChanger={setType} code={codeDuChamp(erreur, "type")} />
        <ChampFichier code={codeDuChamp(erreur, "fichier")} />
        {proposeDateOuverture(types, type) && <ChampDateOuverture erreur={erreur} />}
        {proposeActivation(type) && (
          <label className="case"><input name="activer" type="checkbox" />{t("integration.reprise.depot.activer")}</label>
        )}
        <div className="actions">
          <button type="submit" disabled={depot.isPending}>{t("integration.reprise.depot.valider")}</button>
        </div>
      </form>
      <div role="status" aria-live="polite">
        {depot.isPending && <p>{t("integration.reprise.depot.enCours")}</p>}
        {depot.data !== undefined && <Verdict lot={depot.data} onConsulter={onConsulter} />}
      </div>
    </section>
  );
}
