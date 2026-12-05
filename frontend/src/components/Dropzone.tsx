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
      className={[
        'flex cursor-pointer flex-col items-center justify-center rounded-lg border-2 border-dashed px-6 py-10 text-center transition',
        isDragActive
          ? 'border-indigo-500 bg-indigo-50'
          : 'border-slate-300 bg-white hover:border-slate-400',
        disabled ? 'cursor-not-allowed opacity-60' : '',
      ].join(' ')}
    >
      <input {...getInputProps()} aria-label={`Upload ${noun} files`} />
      <p className="text-sm font-medium text-slate-700">
        {isDragActive
          ? 'Drop to upload'
          : `Drag & drop ${multiple ? `${noun}s` : `a ${noun}`} here`}
      </p>
      <p className="mt-1 text-xs text-slate-500">or click to browse</p>
    </div>
  );
}
