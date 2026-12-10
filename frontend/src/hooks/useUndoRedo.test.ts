import { act, renderHook } from '@testing-library/react';
import { HISTORY_LIMIT, useUndoRedo } from './useUndoRedo';

describe('useUndoRedo', () => {
  it('undoes and redoes edits in order', () => {
    const { result } = renderHook(() => useUndoRedo(0));
    act(() => result.current.commit(1));
    act(() => result.current.commit(2));
    expect(result.current.value).toBe(2);
    act(() => result.current.undo());
    expect(result.current.value).toBe(1);
    act(() => result.current.undo());
    expect(result.current.value).toBe(0);
    expect(result.current.canUndo).toBe(false);
    act(() => result.current.redo());
    act(() => result.current.redo());
    expect(result.current.value).toBe(2);
    expect(result.current.canRedo).toBe(false);
  });

  it('drops the redo stack when a new edit follows an undo', () => {
    const { result } = renderHook(() => useUndoRedo('a'));
    act(() => result.current.commit('b'));
    act(() => result.current.undo());
    act(() => result.current.commit('c'));
    expect(result.current.canRedo).toBe(false);
    act(() => result.current.undo());
    expect(result.current.value).toBe('a');
  });

  it('ignores an edit that changes nothing and undo/redo on an empty stack', () => {
    const { result } = renderHook(() => useUndoRedo(5));
    act(() => result.current.commit(5));
    act(() => result.current.undo());
    act(() => result.current.redo());
    expect(result.current.value).toBe(5);
    expect(result.current.canUndo).toBe(false);
  });

  it('keeps at least the last 20 edits undoable, up to the limit', () => {
    const { result } = renderHook(() => useUndoRedo(0));
    for (let i = 1; i <= 25; i++) act(() => result.current.commit(i));
    expect(result.current.undoDepth).toBe(25);
    for (let i = 0; i < 25; i++) act(() => result.current.undo());
    expect(result.current.value).toBe(0);
    for (let i = 1; i <= HISTORY_LIMIT + 5; i++) act(() => result.current.commit(100 + i));
    expect(result.current.undoDepth).toBe(HISTORY_LIMIT);
  });

  it('reset clears the history', () => {
    const { result } = renderHook(() => useUndoRedo(1));
    act(() => result.current.commit(2));
    act(() => result.current.reset(9));
    expect(result.current.value).toBe(9);
    expect(result.current.canUndo).toBe(false);
    expect(result.current.canRedo).toBe(false);
  });
});
