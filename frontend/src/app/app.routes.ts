import { Routes } from '@angular/router';
import { HomePage } from './pages/home-page/home-page';
import { TreePage } from './pages/tree-page/tree-page';
import { CreateTreePage } from './pages/create-tree-page/create-tree-page';
import { PlacesPage } from './pages/places-page/places-page';

export const routes: Routes = [
  { path: '', component: HomePage, title: 'Branchly' },
  { path: 'trees/create-tree', component: CreateTreePage, title: 'Branchly - Create Tree' },
  { path: 'trees/:treeId', component: TreePage, title: 'Branchly - Tree' },
  { path: 'places', component: PlacesPage, title: 'Branchly - Places' },
  { path: '**', redirectTo: '' },
];
