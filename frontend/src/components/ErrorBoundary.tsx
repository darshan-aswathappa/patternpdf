import { Component, type ErrorInfo, type ReactNode } from 'react';

interface Props {
  children: ReactNode;
}

interface State {
  failed: boolean;
}

/** Last line of defence: a rendering error shows a message and a way back instead of a blank page. */
export class ErrorBoundary extends Component<Props, State> {
  state: State = { failed: false };

  static getDerivedStateFromError(): State {
    return { failed: true };
  }

  componentDidCatch(error: Error, info: ErrorInfo) {
    console.error('Unhandled UI error', error, info.componentStack);
  }

  render() {
    if (!this.state.failed) return this.props.children;
    return (
      <div role="alert" className="alert space-y-3">
        <p>Something went wrong while showing this page.</p>
        <button
          type="button"
          className="pill-btn-secondary pill-btn--sm"
          onClick={() => window.location.assign('/')}
        >
          Back to all tools
        </button>
      </div>
    );
  }
}
