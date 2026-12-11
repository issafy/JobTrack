import { inject, Injectable, signal } from '@angular/core';
import { Observable, of, throwError } from 'rxjs';
import { DEMO_ENTREPRISES } from '../demo-data';
import { Entreprise } from '../models';
import { CandidatureService } from './candidature.service';

export type EntrepriseSaisie = Omit<Entreprise, 'id'>;

/** API : /api/entreprises */
@Injectable({ providedIn: 'root' })
export class EntrepriseService {
  private readonly candidatureService = inject(CandidatureService);

  readonly entreprises = signal<Entreprise[]>(structuredClone(DEMO_ENTREPRISES));
  private nextId = 100;

  parId(id: number): Entreprise | undefined {
    return this.entreprises().find((e) => e.id === id);
  }

  nombreCandidatures(id: number): number {
    return this.candidatureService.candidatures().filter((c) => c.entrepriseId === id).length;
  }

  creer(data: EntrepriseSaisie): Observable<Entreprise> {
    const e: Entreprise = { ...data, id: this.nextId++ };
    this.entreprises.update((list) => [...list, e]);
    return of(e);
  }

  modifier(id: number, data: EntrepriseSaisie): Observable<Entreprise> {
    const e: Entreprise = { ...data, id };
    this.entreprises.update((list) => list.map((x) => (x.id === id ? e : x)));
    return of(e);
  }

  /** Une entreprise liée à des candidatures ne peut pas être supprimée. */
  supprimer(id: number): Observable<void> {
    const n = this.nombreCandidatures(id);
    if (n > 0) {
      const nom = this.parId(id)?.nom ?? 'Cette entreprise';
      return throwError(
        () => new Error(`${nom} est liée à ${n} candidature${n > 1 ? 's' : ''}. Supprimez-les ou réaffectez-les d'abord.`),
      );
    }
    this.entreprises.update((list) => list.filter((e) => e.id !== id));
    return of(undefined);
  }
}
