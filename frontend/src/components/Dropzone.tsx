import { useState } from 'react';
import { useDropzone, type Accept, type FileRejection } from 'react-dropzone';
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

function rejectionText(rejections: FileRejection[], noun: string): string {
  const names = rejections.map((r) => r.file.name).join(', ');
  const tooMany = rejections.some((r) => r.errors.some((e) => e.code === 'too-many-files'));
  return tooMany
    ? 'Only one file is accepted here.'
    : `Not a ${noun}: ${names}. Those files were skipped.`;
}

export function Dropzone({ inputKind, multiple, disabled, onFiles }: DropzoneProps) {
  const noun = NOUN[inputKind];
  const [rejected, setRejected] = useState<string | null>(null);
  const { getRootProps, getInputProps, isDragActive } = useDropzone({
    accept: ACCEPT[inputKind],
    multiple,
    disabled,
    onDrop: (accepted, rejections) => {
      setRejected(rejections.length > 0 ? rejectionText(rejections, noun) : null);
      if (accepted.length > 0) onFiles(accepted);
    },
  });

  return (
    <>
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
      {rejected && (
        <p role="alert" className="note-error">
          {rejected}
        </p>
      )}
    </>
  );
}
