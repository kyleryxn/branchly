import { Component, inject } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { PageHeader } from '../../components/page-header/page-header';

/** Lets the user open a tree by pasting its ID (there's no list-trees endpoint yet). */
@Component({
  imports: [PageHeader, RouterLink],
  selector: 'app-home-page',
  styleUrl: './home-page.scss',
  templateUrl: './home-page.html',
})
export class HomePage {
  private readonly router = inject(Router);

  /**
   * Navigates to the tree page for the given ID.
   *
   * @param rawId the ID as typed, possibly with surrounding spaces
   */
  protected open(rawId: string): void {
    const treeId: string = rawId.trim();
    if (treeId === '') {
      return;
    }

    void this.router.navigate(['/trees', treeId]);
  }
}
