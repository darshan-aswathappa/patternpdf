import type { OptionValues, PipelineStepRequest } from '../api/types';

/** A bundled sample PDF, served from /samples. */
export interface SampleFile {
  path: string;
  name: string;
  pages: number;
}

export const QUARTERLY_REPORT: SampleFile = {
  path: '/samples/quarterly-report.pdf',
  name: 'quarterly-report.pdf',
  pages: 3,
};

export const APPENDIX: SampleFile = {
  path: '/samples/appendix.pdf',
  name: 'appendix.pdf',
  pages: 2,
};

export type ScenarioAction =
  | { kind: 'job'; type: string; options: OptionValues }
  | { kind: 'pipeline'; steps: PipelineStepRequest[] }
  /** Runs the tool once untraced so there is a finished job, then re-runs it with the trace on. */
  | { kind: 'rerun'; type: string; options: OptionValues };

export interface Scenario {
  id: string;
  title: string;
  /** What the viewer is about to watch, in one sentence. */
  blurb: string;
  files: SampleFile[];
  action: ScenarioAction;
  /** The patterns this run is expected to light up, in the order they first appear. */
  patterns: string[];
}

export const SCENARIOS: readonly Scenario[] = [
  {
    id: 'merge',
    title: 'Merge two PDFs',
    blurb:
      'One tool from start to finish: the request comes in, the tool is built, it does its work, and progress is reported back.',
    files: [QUARTERLY_REPORT, APPENDIX],
    action: { kind: 'job', type: 'merge', options: {} },
    patterns: [
      'facade',
      'state',
      'singleton',
      'factory',
      'decorator',
      'command',
      'observer',
      'bridge',
      'template-method',
      'adapter',
    ],
  },
  {
    id: 'compress',
    title: 'Compress, heavy',
    blurb:
      'A tool whose method can be swapped: the compression level picks a shared, ready-made helper.',
    files: [QUARTERLY_REPORT],
    action: { kind: 'job', type: 'compress', options: { level: 'HEAVY' } },
    patterns: [
      'facade',
      'state',
      'singleton',
      'factory',
      'flyweight',
      'decorator',
      'command',
      'observer',
      'bridge',
      'template-method',
      'adapter',
      'strategy',
    ],
  },
  {
    id: 'pipeline',
    title: 'Pipeline: rotate, watermark, compress',
    blurb:
      'Three tools chained into one job: it is put together step by step, then run as if it were a single tool.',
    files: [QUARTERLY_REPORT],
    action: {
      kind: 'pipeline',
      steps: [
        { type: 'rotate', options: { angle: 90 } },
        { type: 'watermark', options: { text: 'DRAFT', position: 'DIAGONAL' } },
        { type: 'compress', options: { level: 'MEDIUM' } },
      ],
    },
    patterns: [
      'facade',
      'builder',
      'singleton',
      'factory',
      'flyweight',
      'decorator',
      'state',
      'command',
      'observer',
      'composite',
      'bridge',
      'template-method',
      'adapter',
      'strategy',
    ],
  },
  {
    id: 'rerun',
    title: 'Re-run a finished job',
    blurb: 'Compress once, then repeat it: the second request is copied from the first job.',
    files: [QUARTERLY_REPORT],
    action: { kind: 'rerun', type: 'compress', options: { level: 'HEAVY' } },
    patterns: [
      'facade',
      'prototype',
      'singleton',
      'factory',
      'flyweight',
      'decorator',
      'state',
      'command',
      'observer',
      'bridge',
      'template-method',
      'adapter',
      'strategy',
    ],
  },
];

export function findScenario(id: string): Scenario | undefined {
  return SCENARIOS.find((scenario) => scenario.id === id);
}
