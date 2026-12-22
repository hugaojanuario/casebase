import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { bootstrapApplication } from '@angular/platform-browser';
import { provideRouter } from '@angular/router';

import { apiKey } from './app/api-key';
import { App } from './app/app';
import { Access } from './app/pages/access';
import { Evaluation } from './app/pages/evaluation';
import { Import } from './app/pages/import';
import { Modules } from './app/pages/modules';
import { Repositories } from './app/pages/repositories';
import { Search } from './app/pages/search';
import { StatusPage } from './app/pages/status';
import { Triage } from './app/pages/triage';

bootstrapApplication(App, {
  providers: [
    provideHttpClient(withInterceptors([apiKey])),
    provideRouter([
      { path: '', component: Search },
      { path: 'triage', component: Triage },
      { path: 'import', component: Import },
      { path: 'repositories', component: Repositories },
      { path: 'modules', component: Modules },
      { path: 'access', component: Access },
      { path: 'status', component: StatusPage },
      { path: 'evaluation', component: Evaluation },
      { path: '**', redirectTo: '' },
    ]),
  ],
}).catch(console.error);
