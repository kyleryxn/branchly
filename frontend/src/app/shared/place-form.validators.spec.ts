import { placeNameGroup, placeParentGroup, toPlaceNameRequest, toPlaceParentRequest } from './place-form.validators';

describe('placeNameGroup', () => {
  it('Is valid with only a name', () => {
    const group = placeNameGroup({ name: 'Hermannstadt' });

    expect(group.valid).toBe(true);
  });

  it('Requires a name that is not only spaces', () => {
    const group = placeNameGroup({ name: '   ' });

    expect(group.controls.name.hasError('required')).toBe(true);
  });

  it('Rejects a language that is not a language code', () => {
    const group = placeNameGroup({ name: 'Hermannstadt', language: 'German' });

    expect(group.controls.language.hasError('pattern')).toBe(true);
  });

  it('Rejects years that end before they start', () => {
    const group = placeNameGroup({ name: 'Kristiania', fromYear: 1924, toYear: 1877 });

    expect(group.hasError('yearOrder')).toBe(true);
  });
});

describe('placeParentGroup', () => {
  it('Requires a parent place', () => {
    expect(placeParentGroup().controls.parent.hasError('required')).toBe(true);
  });

  it('Allows a range that is open at one end', () => {
    const group = placeParentGroup({ parentId: 'kyklades', parentName: 'Kyklades', fromYear: 1833 });

    expect(group.valid).toBe(true);
  });
});

describe('toPlaceNameRequest', () => {
  it('Trims the name and leaves out an empty language and years', () => {
    expect(toPlaceNameRequest({ name: ' Nagyszeben ', language: '', fromYear: null, toYear: null })).toEqual({
      name: 'Nagyszeben',
      language: undefined,
      fromYear: undefined,
      toYear: undefined,
    });
  });
});

describe('toPlaceParentRequest', () => {
  it('Keeps the parent and only the years that were entered', () => {
    expect(toPlaceParentRequest({ parent: { id: 'ottoman' }, fromYear: null, toYear: 1832 })).toEqual({
      parentId: 'ottoman',
      fromYear: undefined,
      toYear: 1832,
    });
  });
});
