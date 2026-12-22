import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { bootstrapApplication } from '@angular/platform-browser';
import { provideRouter } from '@angular/router';

import { apiKey } from './app/api-key';
import { App } from './app/app';
import { Evaluation } from './app/pages/evaluation';
import { Search } from './app/pages/search';
import { Triage } from './app/pages/triage';

bootstrapApplication(App, {
  providers: [
    provideHttpClient(withInterceptors([apiKey])),
    provideRouter([
      { path: '', component: Search },
      { path: 'triage', component: Triage },
      { path: 'evaluation', component: Evaluation },
      { path: '**', redirectTo: '' },
    ]),
  ],
}).catch(console.error);
