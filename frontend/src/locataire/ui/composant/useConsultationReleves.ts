import { useState } from "react";
import { TOUS_LES_JOURS, type CriteresReleves } from "../../domaine/modele/Licences";

/** Jours et page consultés de l'historique des licences ; changer de jours ramène à la première page. */
export interface ConsultationReleves {
  readonly criteres: CriteresReleves;
  readonly page: number;
  readonly filtrer: (criteres: CriteresReleves) => void;
  readonly changerPage: (page: number) => void;
}

export function useConsultationReleves(): ConsultationReleves {
  const [criteres, setCriteres] = useState(TOUS_LES_JOURS);
  const [page, setPage] = useState(1);
  return { criteres, page, changerPage: setPage, filtrer: (nouveaux) => { setCriteres(nouveaux); setPage(1); } };
}
