import { Component } from '@angular/core';
import { CreateTreeForm } from '../../components/forms/create-tree-form/create-tree-form';

/** The page at `/trees/create-tree`, which shows the form for creating a tree. */
@Component({
  imports: [CreateTreeForm],
  selector: 'app-create-tree-page',
  styleUrl: './create-tree-page.scss',
  templateUrl: './create-tree-page.html',
})
export class CreateTreePage {}
