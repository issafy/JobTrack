# Services

Every service follows the same pattern, so switching to the real API only changes the inside of the methods:

- **A signal holds the data** (`entreprises`, `candidatures`, …). Components read it and refresh themselves.
- **Every action returns an `Observable`**, like `HttpClient` does. Today it is `of(...)` on demo data; tomorrow it becomes `this.http.post(...)`, followed by a `tap(...)` that updates the signal.
- **A business-rule error is an Observable error** (`throwError`) carrying a message in French, like a 409 or 400 from Spring would.

Example of switching for `EntrepriseService.creer`:

```ts
// today
creer(data: Omit<Entreprise, 'id'>): Observable<Entreprise> {
  const e = { ...data, id: this.nextId++ };
  this.entreprises.update((list) => [...list, e]);
  return of(e);
}

// with the API
creer(data: Omit<Entreprise, 'id'>): Observable<Entreprise> {
  return this.http.post<Entreprise>(`${API}/entreprises`, data).pipe(
    tap((e) => this.entreprises.update((list) => [...list, e])),
  );
}
```

Also add a `charger()` method per service (`GET` on the list) and call it when the user logs in.
