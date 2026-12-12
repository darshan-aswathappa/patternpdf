import { KIND_LABEL, PATTERNS, findPattern, patternsOfKind } from './patternCatalog';
import { SCENARIOS } from './patternScenarios';

/** The ids the server's Pattern enum sends, in the same order. */
const SERVER_IDS = [
  'singleton',
  'factory',
  'builder',
  'prototype',
  'flyweight',
  'adapter',
  'decorator',
  'composite',
  'bridge',
  'facade',
  'strategy',
  'command',
  'template-method',
  'state',
  'observer',
];

describe('pattern catalog', () => {
  it('covers exactly the patterns the server can trace', () => {
    expect([...PATTERNS.map((p) => p.id)].sort()).toEqual([...SERVER_IDS].sort());
  });

  it('gives every pattern a usage sentence, a process, participants and files', () => {
    for (const pattern of PATTERNS) {
      expect(pattern.usage.length, pattern.id).toBeGreaterThan(40);
      expect(pattern.during, pattern.id).not.toBe('');
      expect(pattern.participants.length, pattern.id).toBeGreaterThan(0);
      expect(pattern.files.length, pattern.id).toBeGreaterThan(0);
    }
  });

  it('is honest about the loose fits', () => {
    const withCaveat = PATTERNS.filter((p) => p.caveat).map((p) => p.id);
    expect(withCaveat).toEqual(expect.arrayContaining(['prototype', 'flyweight', 'bridge']));
  });

  it('groups the patterns by their textbook kind', () => {
    expect(patternsOfKind('creational').map((p) => p.id)).toEqual([
      'singleton',
      'factory',
      'builder',
      'prototype',
    ]);
    expect(patternsOfKind('behavioral')).toHaveLength(5);
    expect(Object.keys(KIND_LABEL)).toHaveLength(3);
  });

  it('finds a pattern by id', () => {
    expect(findPattern('state')?.name).toBe('State');
    expect(findPattern('nope')).toBeUndefined();
  });
});

describe('scenarios', () => {
  it('only promise patterns that exist in the catalog, each at most once', () => {
    for (const scenario of SCENARIOS) {
      for (const id of scenario.patterns)
        expect(findPattern(id), `${scenario.id}/${id}`).toBeDefined();
      expect(new Set(scenario.patterns).size, scenario.id).toBe(scenario.patterns.length);
    }
  });

  it('give every scenario at least one sample file', () => {
    for (const scenario of SCENARIOS) expect(scenario.files.length, scenario.id).toBeGreaterThan(0);
  });
});
