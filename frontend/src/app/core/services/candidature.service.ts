import { Injectable, signal } from '@angular/core';
import { Observable, of, throwError } from 'rxjs';
import { DEMO_CANDIDATURES, DEMO_HISTORIQUE } from '../demo-data';
import { Candidature, HistoriqueStatut, Statut } from '../models';
import { aujourdhuiIso, LIBELLES_STATUT, transitionPermise } from '../regles';

export type CandidatureSaisie = Omit<Candidature, 'id' | 'statut'>;

/** API : /api/candidatures et PATCH /api/candidatures/{id}/statut */
@Injectable({ providedIn: 'root' })
export class CandidatureService {
  readonly candidatures = signal<Candidature[]>(structuredClone(DEMO_CANDIDATURES));
  readonly historique = signal<HistoriqueStatut[]>(structuredClone(DEMO_HISTORIQUE));

  private nextId = 100;
  private nextHistId = 100;

  parId(id: number): Candidature | undefined {
    return this.candidatures().find((c) => c.id === id);
  }

  historiqueDe(candidatureId: number): HistoriqueStatut[] {
    return this.historique()
      .filter((h) => h.candidatureId === candidatureId)
      .sort((a, b) => b.date.localeCompare(a.date) || b.id - a.id);
  }

  /** Une nouvelle candidature a le statut « envoyé ». */
  creer(data: CandidatureSaisie): Observable<Candidature> {
    const c: Candidature = { ...data, id: this.nextId++, statut: 'ENVOYE' };
    this.candidatures.update((list) => [c, ...list]);
    this.ajouterHistorique(c.id, null, 'ENVOYE');
    return of(c);
  }

  modifier(id: number, data: CandidatureSaisie): Observable<Candidature> {
    let maj: Candidature | undefined;
    this.candidatures.update((list) =>
      list.map((c) => (c.id === id ? (maj = { ...c, ...data }) : c)),
    );
    return maj ? of(maj) : throwError(() => new Error('Candidature introuvable.'));
  }

  supprimer(id: number): Observable<void> {
    this.candidatures.update((list) => list.filter((c) => c.id !== id));
    this.historique.update((list) => list.filter((h) => h.candidatureId !== id));
    return of(undefined);
  }

  changerStatut(id: number, nouveau: Statut): Observable<Candidature> {
    const c = this.parId(id);
    if (!c) return throwError(() => new Error('Candidature introuvable.'));
    if (!transitionPermise(c.statut, nouveau)) {
      return throwError(
        () => new Error(`Passage de « ${LIBELLES_STATUT[c.statut]} » à « ${LIBELLES_STATUT[nouveau]} » non autorisé.`),
      );
    }
    const maj = { ...c, statut: nouveau };
    this.candidatures.update((list) => list.map((x) => (x.id === id ? maj : x)));
    this.ajouterHistorique(id, c.statut, nouveau);
    return of(maj);
  }

  private ajouterHistorique(candidatureId: number, ancien: Statut | null, nouveau: Statut): void {
    this.historique.update((list) => [
      ...list,
      { id: this.nextHistId++, candidatureId, ancienStatut: ancien, nouveauStatut: nouveau, date: aujourdhuiIso() },
    ]);
  }
}
