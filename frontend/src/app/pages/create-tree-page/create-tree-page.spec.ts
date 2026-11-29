import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { CreateTreePage } from './create-tree-page';

describe('CreateTreePage', () => {
  let fixture: ComponentFixture<CreateTreePage>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [CreateTreePage],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();

    fixture = TestBed.createComponent(CreateTreePage);
    await fixture.whenStable();
  });

  it('Shows the create tree form', () => {
    const page = fixture.nativeElement as HTMLElement;

    expect(page.querySelector('app-create-tree-form')).not.toBeNull();
    expect(page.querySelector('#tree-name')).not.toBeNull();
  });
});
