import { describe, expect, it } from 'vitest';
import { serializeCsv } from './csv';

describe('serializeCsv', () => {
  it('quotes cells, preserves commas and newlines, and escapes quotes', () => {
    expect(serializeCsv(['Name', 'Note'], [['Rice, premium', 'Said "ready"\nnow']]))
      .toBe('\uFEFF"Name","Note"\r\n"Rice, premium","Said ""ready""\nnow"');
  });

  it('neutralizes spreadsheet formulas in text cells without changing numbers', () => {
    expect(serializeCsv(['Text', 'Amount'], [['=1+1', ' -SUM(A1:A2)'], [-12.5, 0]]))
      .toBe('\uFEFF"Text","Amount"\r\n"\'=1+1","\' -SUM(A1:A2)"\r\n"-12.5","0"');
  });

  it('serializes missing values as empty cells', () => {
    expect(serializeCsv(['Name', 'Optional'], [['Supplier', null]]))
      .toBe('\uFEFF"Name","Optional"\r\n"Supplier",""');
  });
});
