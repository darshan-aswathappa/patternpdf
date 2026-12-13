import { fireEvent, render, screen } from '@testing-library/react';
import type { TraceStep } from '../../api/types';
import { TraceLog } from './TraceLog';

const step = (seq: number): TraceStep => ({
  seq,
  pattern: 'facade',
  role: 'Facade',
  site: `Site.method${seq}`,
  detail: `detail ${seq}`,
  thread: 'main',
  atMillis: seq,
});

/** jsdom does no layout, so give the list a size: 300px window onto 1000px of lines. */
function sizeTheList(list: HTMLElement, scrollTop: number) {
  Object.defineProperty(list, 'scrollHeight', { configurable: true, value: 1000 });
  Object.defineProperty(list, 'clientHeight', { configurable: true, value: 300 });
  list.scrollTop = scrollTop;
}

describe('TraceLog', () => {
  const scrollIntoView = vi.fn();
  beforeEach(() => {
    scrollIntoView.mockReset();
    Element.prototype.scrollIntoView = scrollIntoView;
  });

  it('says so, in plain words, when nothing is recorded', () => {
    render(<TraceLog steps={[]} onSelect={() => {}} />);
    expect(screen.getByText('Nothing recorded yet.')).toBeInTheDocument();
  });

  it('follows new lines while the viewer is at the bottom', () => {
    const { rerender } = render(<TraceLog steps={[step(1)]} onSelect={() => {}} />);
    const list = screen.getByRole('list', { name: 'What the server recorded' });
    sizeTheList(list, 700);
    fireEvent.scroll(list);
    rerender(<TraceLog steps={[step(1), step(2)]} onSelect={() => {}} />);
    expect(list.scrollTop).toBe(1000);
  });

  it('leaves the viewer alone once they scroll up, and follows again when they return to the bottom', () => {
    const { rerender } = render(<TraceLog steps={[step(1)]} onSelect={() => {}} />);
    const list = screen.getByRole('list', { name: 'What the server recorded' });
    sizeTheList(list, 100);
    fireEvent.scroll(list);
    rerender(<TraceLog steps={[step(1), step(2)]} onSelect={() => {}} />);
    expect(list.scrollTop).toBe(100);

    list.scrollTop = 690;
    fireEvent.scroll(list);
    rerender(<TraceLog steps={[step(1), step(2), step(3)]} onSelect={() => {}} />);
    expect(list.scrollTop).toBe(1000);
  });

  it('never scrolls the page, only its own box', () => {
    const { rerender } = render(<TraceLog steps={[step(1)]} onSelect={() => {}} />);
    rerender(<TraceLog steps={[step(1), step(2)]} onSelect={() => {}} />);
    expect(scrollIntoView).not.toHaveBeenCalled();
  });
});
