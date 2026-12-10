import { useCallback, useMemo, useReducer } from 'react';

/** How many snapshots are kept; older ones are dropped. */
export const HISTORY_LIMIT = 100;

interface History<T> {
  past: readonly T[];
  present: T;
  future: readonly T[];
}

type Action<T> =
  | { type: 'commit'; value: T }
  | { type: 'undo' }
  | { type: 'redo' }
  | { type: 'reset'; value: T };

function reducer<T>(state: History<T>, action: Action<T>): History<T> {
  switch (action.type) {
    case 'commit':
      if (Object.is(action.value, state.present)) return state;
      return {
        past: [...state.past, state.present].slice(-HISTORY_LIMIT),
        present: action.value,
        future: [],
      };
    case 'undo': {
      if (state.past.length === 0) return state;
      const previous = state.past[state.past.length - 1];
      return {
        past: state.past.slice(0, -1),
        present: previous,
        future: [state.present, ...state.future],
      };
    }
    case 'redo': {
      if (state.future.length === 0) return state;
      const [next, ...rest] = state.future;
      return { past: [...state.past, state.present], present: next, future: rest };
    }
    case 'reset':
      return { past: [], present: action.value, future: [] };
  }
}

/**
 * Pattern: Memento — Role: Caretaker
 * Why: keeps the stack of snapshots and hands them back on undo / redo, but never looks inside one. The
 * originator (the page organizer) creates a snapshot for each edit and applies whichever one it gets back.
 * A new edit after an undo discards the redo stack, like every editor.
 */
export function useUndoRedo<T>(initial: T) {
  const [state, dispatch] = useReducer(reducer<T>, {
    past: [],
    present: initial,
    future: [],
  });

  const commit = useCallback((value: T) => dispatch({ type: 'commit', value }), []);
  const undo = useCallback(() => dispatch({ type: 'undo' }), []);
  const redo = useCallback(() => dispatch({ type: 'redo' }), []);
  const reset = useCallback((value: T) => dispatch({ type: 'reset', value }), []);

  return useMemo(
    () => ({
      value: state.present,
      commit,
      undo,
      redo,
      reset,
      canUndo: state.past.length > 0,
      canRedo: state.future.length > 0,
      undoDepth: state.past.length,
    }),
    [state, commit, undo, redo, reset],
  );
}
