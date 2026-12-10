import { useDropzone, type Accept } from 'react-dropzone';
import type { InputKind } from '../api/types';

const ACCEPT: Record<InputKind, Accept> = {
  PDF: { 'application/pdf': ['.pdf'] },
  IMAGE: { 'image/jpeg': ['.jpg', '.jpeg'], 'image/png': ['.png'] },
  PROTECTED_PDF: { 'application/pdf': ['.pdf'] },
};

const NOUN: Record<InputKind, string> = {
  PDF: 'PDF',
  IMAGE: 'JPG or PNG image',
  PROTECTED_PDF: 'protected PDF',
};

interface DropzoneProps {
  inputKind: InputKind;
  multiple: boolean;
  disabled?: boolean;
  onFiles: (files: File[]) => void;
}

export function Dropzone({ inputKind, multiple, disabled, onFiles }: DropzoneProps) {
  const { getRootProps, getInputProps, isDragActive } = useDropzone({
    accept: ACCEPT[inputKind],
    multiple,
    disabled,
    onDrop: (accepted) => accepted.length > 0 && onFiles(accepted),
  });
  const noun = NOUN[inputKind];

  return (
    <div
      {...getRootProps()}
      className={['dropzone', isDragActive ? 'is-active' : '', disabled ? 'is-disabled' : '']
        .filter(Boolean)
        .join(' ')}
    >
      <input {...getInputProps()} aria-label={`Upload ${noun} files`} />
      <p className="dropzone-title">
        {isDragActive
          ? 'Drop to upload'
          : `Drag & drop ${multiple ? `${noun}s` : `a ${noun}`} here`}
      </p>
      <p className="dropzone-sub">or click to browse</p>
      <span className="pill-btn" aria-hidden="true">
        Choose files
      </span>
    </div>
  );
}
