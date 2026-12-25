import { useTranslation } from "react-i18next";
import { formaterListe } from "../../../commun/domaine/regle/formatsLocaux";
import type { Controles, Facteur, ReferencesMenu, ResultatRegle, Violation } from "../../domaine/modele/Composition";
import { libelleDe, valeurDuFacteur } from "../../domaine/regle/composition";

/** Facteur de l'équilibre de coût qui nomme un mets sans intervalle (sa valeur est l'identifiant du mets). */
const FACTEUR_METS = "metsNonClasse";

interface Proprietes {
  readonly controles: Controles;
  readonly references: ReferencesMenu;
  readonly noms: ReadonlyMap<string, string>;
  /** Place le focus sur la cellule du repas en cause (en affichant son jour). */
  readonly onAller: (jour: number, typeRepasId: string) => void;
}

/**
 * Résultat écrit d'une règle : « Conforme », « Stratégie indisponible », sinon « Bloquant » ou « Avertissement » selon sa sévérité
 * (jamais la couleur seule).
 */
function statutDe(regle: ResultatRegle): string {
  if (regle.statut === "CONFORME") return "CONFORME";
  if (regle.statut === "STRATEGIE_INDISPONIBLE") return "INDISPONIBLE";
  return regle.severite === "BLOQUANTE" ? "BLOQUANT" : "AVERTISSEMENT";
}

/** Facteur écrit ; un mets non classé est nommé (un mets sans version active est dit tel), jamais par son identifiant. */
function texteDuFacteur(facteur: Facteur, { references, noms }: Pick<Proprietes, "references" | "noms">,
  t: ReturnType<typeof useTranslation>["t"], langue: string): string {
  const valeur = facteur.code === FACTEUR_METS ? noms.get(facteur.valeur) ?? t("menu.grille.metsInactif")
    : valeurDuFacteur(facteur, references, langue);
  return t(`menu.controles.facteur.${facteur.code}`, { valeur });
}

interface ProprietesViolation extends Omit<Proprietes, "controles"> {
  readonly violation: Violation;
}

/** Violation située et expliquée (ADR 0104) : repas, mets en cause, facteurs, et le lien vers la cellule. */
function ElementViolation({ violation, references, noms, onAller }: ProprietesViolation) {
  const { t, i18n } = useTranslation();
  const repas = libelleDe(references.typesRepas, violation.typeRepasId, i18n.language);
  const mets = violation.mets.map((id) => noms.get(id) ?? t("menu.grille.metsInactif"));
  return (
    <li>
      <p>{t("menu.controles.emplacement", { jour: violation.jour, repas })}</p>
      {mets.length > 0 && <p>{t("menu.controles.mets", { mets: formaterListe(mets, i18n.language) })}</p>}
      <ul>
        {violation.facteurs.map((facteur) => (
          <li key={`${facteur.code}-${facteur.valeur}`}>{texteDuFacteur(facteur, { references, noms }, t, i18n.language)}</li>
        ))}
      </ul>
      <button type="button" onClick={() => onAller(violation.jour, violation.typeRepasId)}>
        {t("menu.controles.aller", { jour: violation.jour, repas })}
      </button>
    </li>
  );
}

/**
 * Carte « Contrôles du cycle » (EF-20 à EF-22) : chaque règle appliquée, son résultat écrit et l'emplacement de ses violations ; elle
 * dit si ce sont les règles actives de son site ou celles figées à son approbation (VF-90).
 */
export function CarteControles({ controles, references, noms, onAller }: Proprietes) {
  const { t, i18n } = useTranslation();
  return (
    <section aria-labelledby="titre-controles">
      <h2 id="titre-controles">{t("menu.controles.titre")}</h2>
      <p>{controles.estBloquant ? t("menu.controles.bloquant") : t("menu.controles.soumissible")}</p>
      <p>{controles.reglesFigeesLe === null ? t("menu.controles.reglesActives")
        : t("menu.controles.reglesFigees", { date: new Intl.DateTimeFormat(i18n.language, { dateStyle: "long" })
          .format(new Date(controles.reglesFigeesLe)) })}</p>
      {controles.regles.length === 0 ? <p>{t("menu.controles.aucuneRegle")}</p> : (
        <ul className="liste-controles">
          {controles.regles.map((regle) => (
            <li key={regle.regleId}>
              <p className="resultat-regle">
                <strong>{t(`menu.strategie.${regle.strategie}.nom`, { defaultValue: regle.strategie })}</strong>
                <span className="pastille">{t(`menu.controles.statut.${statutDe(regle)}`)}</span>
              </p>
              {regle.facteurs.length > 0 && (
                <ul className="liste-facteurs">
                  {regle.facteurs.map((facteur) => (
                    <li key={`${facteur.code}-${facteur.valeur}`}>{texteDuFacteur(facteur, { references, noms }, t, i18n.language)}</li>
                  ))}
                </ul>
              )}
              {regle.violations.length > 0 && (
                <ul className="liste-violations">
                  {regle.violations.map((violation) => (
                    <ElementViolation key={`${String(violation.jour)}-${violation.typeRepasId}-${violation.mets.join()}`} violation={violation}
                      references={references} noms={noms} onAller={onAller} />
                  ))}
                </ul>
              )}
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}
