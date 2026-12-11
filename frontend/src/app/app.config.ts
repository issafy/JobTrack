import { registerLocaleData } from '@angular/common';
import localeFr from '@angular/common/locales/fr';
import { ApplicationConfig, LOCALE_ID, provideBrowserGlobalErrorListeners } from '@angular/core';
import { provideRouter, withComponentInputBinding, withInMemoryScrolling } from '@angular/router';
import { routes } from './app.routes';

// Dates et nombres au format français (DatePipe, DecimalPipe, PercentPipe…)
registerLocaleData(localeFr);

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideRouter(
      routes,
      // Les paramètres de route (ex. :id) arrivent directement dans les input() des pages
      withComponentInputBinding(),
      // Les liens d'ancre de la page d'accueil (#fonctionnalites…) font défiler la page
      withInMemoryScrolling({ anchorScrolling: 'enabled', scrollPositionRestoration: 'enabled' }),
    ),
    { provide: LOCALE_ID, useValue: 'fr' },
    // Avec l'API : provideHttpClient(withInterceptors([authInterceptor]))
  ],
};
