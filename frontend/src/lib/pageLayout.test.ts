import { initialLayout, isUnchanged, movePage, removePage, rotatePage, toPlan } from './pageLayout';

describe('pageLayout', () => {
  it('starts with every page in order and unrotated', () => {
    expect(initialLayout(3)).toEqual([
      { page: 1, rotation: 0 },
      { page: 2, rotation: 0 },
      { page: 3, rotation: 0 },
    ]);
    expect(initialLayout(-2)).toEqual([]);
  });

  it('rotates a page both ways and wraps around', () => {
    const start = initialLayout(2);
    const right = rotatePage(start, 2, 90);
    expect(right[1].rotation).toBe(90);
    expect(rotatePage(right, 2, -90)[1].rotation).toBe(0);
    expect(rotatePage(start, 1, -90)[0].rotation).toBe(270);
    expect(
      rotatePage(rotatePage(rotatePage(rotatePage(start, 1, 90), 1, 90), 1, 90), 1, 90)[0].rotation,
    ).toBe(0);
  });

  it('never changes an earlier snapshot', () => {
    const before = initialLayout(3);
    const snapshot = JSON.stringify(before);
    rotatePage(before, 1, 90);
    removePage(before, 2);
    movePage(before, 0, 2);
    expect(JSON.stringify(before)).toBe(snapshot);
  });

  it('removes and moves pages', () => {
    const start = initialLayout(4);
    expect(removePage(start, 2).map((i) => i.page)).toEqual([1, 3, 4]);
    expect(movePage(start, 0, 2).map((i) => i.page)).toEqual([2, 3, 1, 4]);
    expect(movePage(start, 3, 0).map((i) => i.page)).toEqual([4, 1, 2, 3]);
  });

  it('ignores moves outside the layout', () => {
    const start = initialLayout(2);
    expect(movePage(start, 0, 5)).toBe(start);
    expect(movePage(start, 1, 1)).toBe(start);
  });

  it('writes the plan the backend expects', () => {
    const layout = rotatePage(movePage(removePage(initialLayout(4), 2), 0, 2), 4, 90);
    expect(toPlan(layout)).toBe('3,4:90,1');
    expect(toPlan([])).toBe('');
  });

  it('knows when nothing changed', () => {
    expect(isUnchanged(initialLayout(3), 3)).toBe(true);
    expect(isUnchanged(removePage(initialLayout(3), 3), 3)).toBe(false);
    expect(isUnchanged(rotatePage(initialLayout(3), 1, 90), 3)).toBe(false);
    expect(isUnchanged(movePage(initialLayout(3), 0, 1), 3)).toBe(false);
  });
});
