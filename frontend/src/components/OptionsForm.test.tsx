import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { useState } from 'react';
import type { OptionDescriptor } from '../api/types';
import { initialValues, toRequestOptions } from '../lib/options';
import { OptionsForm } from './OptionsForm';

const splitOptions: OptionDescriptor[] = [
  {
    name: 'mode',
    label: 'Mode',
    kind: 'SELECT',
    required: true,
    defaultValue: 'EVERY_PAGE',
    choices: [
      { value: 'EVERY_PAGE', label: 'Every page' },
      { value: 'RANGES', label: 'By ranges' },
      { value: 'FIXED_SIZE', label: 'Every N pages' },
    ],
    help: null,
    visibleWhen: null,
  },
  {
    name: 'ranges',
    label: 'Page ranges',
    kind: 'TEXT',
    required: true,
    defaultValue: null,
    choices: [],
    help: 'e.g. 1-3,5',
    visibleWhen: { option: 'mode', equals: 'RANGES' },
  },
  {
    name: 'pagesPerFile',
    label: 'Pages per file',
    kind: 'NUMBER',
    required: true,
    defaultValue: '2',
    choices: [],
    help: null,
    visibleWhen: { option: 'mode', equals: 'FIXED_SIZE' },
  },
];

function Harness() {
  const [values, setValues] = useState(() => initialValues(splitOptions));
  return (
    <OptionsForm
      options={splitOptions}
      values={values}
      onChange={(name, value) => setValues({ ...values, [name]: value })}
    />
  );
}

describe('OptionsForm', () => {
  it('hides options whose visibleWhen condition is not met', () => {
    render(<Harness />);
    expect(screen.getByLabelText(/Mode/)).toBeInTheDocument();
    expect(screen.queryByLabelText(/Page ranges/)).not.toBeInTheDocument();
    expect(screen.queryByLabelText(/Pages per file/)).not.toBeInTheDocument();
  });

  it('shows dependent options when the controlling value changes', async () => {
    render(<Harness />);
    await userEvent.selectOptions(screen.getByLabelText(/Mode/), 'RANGES');
    expect(screen.getByLabelText(/Page ranges/)).toBeInTheDocument();
    expect(screen.queryByLabelText(/Pages per file/)).not.toBeInTheDocument();

    await userEvent.selectOptions(screen.getByLabelText(/Mode/), 'FIXED_SIZE');
    expect(screen.getByLabelText(/Pages per file/)).toBeInTheDocument();
    expect(screen.queryByLabelText(/Page ranges/)).not.toBeInTheDocument();
  });

  it('only submits visible options and converts numbers', () => {
    const values = { mode: 'FIXED_SIZE', ranges: '1-3', pagesPerFile: '4' };
    expect(toRequestOptions(splitOptions, values)).toEqual({ mode: 'FIXED_SIZE', pagesPerFile: 4 });
  });
});

describe('OptionsForm password fields', () => {
  const encryptOptions: OptionDescriptor[] = [
    {
      name: 'userPassword',
      label: 'Password',
      kind: 'PASSWORD',
      required: true,
      defaultValue: null,
      choices: [],
      help: 'Needed to open the PDF',
      visibleWhen: null,
    },
  ];

  it('renders PASSWORD options as masked inputs that browsers will not autofill', () => {
    render(
      <OptionsForm options={encryptOptions} values={{ userPassword: '' }} onChange={() => {}} />,
    );
    const input = screen.getByLabelText(/Password/);
    expect(input).toHaveAttribute('type', 'password');
    expect(input).toHaveAttribute('autocomplete', 'new-password');
  });

  it('sends the typed password like any other text option', () => {
    expect(toRequestOptions(encryptOptions, { userPassword: ' s3cret ' })).toEqual({
      userPassword: 's3cret',
    });
  });
});
