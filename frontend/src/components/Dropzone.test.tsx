import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { Dropzone } from './Dropzone';

describe('Dropzone', () => {
  it('passes accepted files on', async () => {
    const onFiles = vi.fn();
    render(<Dropzone inputKind="PDF" multiple={false} onFiles={onFiles} />);
    const file = new File(['%PDF-1'], 'a.pdf', { type: 'application/pdf' });
    await userEvent.upload(screen.getByLabelText(/Upload PDF files/), file);
    expect(onFiles).toHaveBeenCalledWith([file]);
  });

  it('tells the user which files were skipped', async () => {
    const onFiles = vi.fn();
    render(<Dropzone inputKind="PDF" multiple onFiles={onFiles} />);
    const input = screen.getByLabelText(/Upload PDF files/);
    await userEvent.upload(input, new File(['x'], 'notes.txt', { type: 'text/plain' }), {
      applyAccept: false,
    });
    expect(await screen.findByRole('alert')).toHaveTextContent('notes.txt');
    expect(onFiles).not.toHaveBeenCalled();
  });
});
