import { Component, input } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  imports: [
    RouterLink
  ],
  selector: 'app-page-header',
  styleUrl: './page-header.scss',
  templateUrl: './page-header.html',
})
export class PageHeader {
  /** The page's `<h1>` text */
  readonly heading = input.required<string>();

  /** Where the back link goes; no back link is shown when this is unset. */
  readonly backLink = input<string>();

  /** The back link's text, after the arrow. */
  readonly backLabel = input('Back');
}
