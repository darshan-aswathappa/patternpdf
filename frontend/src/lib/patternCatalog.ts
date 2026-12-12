export type PatternKind = 'creational' | 'structural' | 'behavioral';

export interface Participant {
  /** Class or interface name as it appears in the code. */
  name: string;
  /** The part it plays in the pattern, e.g. "Invoker". */
  role: string;
}

export interface PatternInfo {
  /** Matches the id the server sends in each trace step. */
  id: string;
  name: string;
  kind: PatternKind;
  /** One sentence: how this pattern is used in PatternPDF. */
  usage: string;
  /** The process it takes part in, for patterns that work during a process rather than in one feature. */
  during: string;
  participants: Participant[];
  /** Where the code lives, relative to backend/src/main/java/edu/neu/patternpdf (or frontend/src). */
  files: string[];
  /** Set when the code is only a loose fit for the textbook pattern; say so instead of overclaiming. */
  caveat?: string;
}

export const KIND_LABEL: Record<PatternKind, string> = {
  creational: 'Creational',
  structural: 'Structural',
  behavioral: 'Behavioral',
};

export const PATTERNS: readonly PatternInfo[] = [
  {
    id: 'singleton',
    name: 'Singleton',
    kind: 'creational',
    usage:
      'The app keeps just one copy of a few key helpers, such as the tool factory and the job runner, and everyone shares it. That way there is one queue of work and one list of listeners, not several competing ones.',
    during: 'Every request: the same factory serves each tool you run.',
    participants: [
      { name: 'OperationFactory', role: 'The one shared factory' },
      { name: 'JobExecutor', role: 'The one shared job runner' },
      { name: 'SimpleJobEventPublisher', role: 'The one shared announcer' },
    ],
    files: [
      'domain/operation/factory/OperationFactory.java',
      'domain/command/JobExecutor.java',
      'domain/event/SimpleJobEventPublisher.java',
    ],
    caveat:
      'The framework (Spring) guarantees the single copy. We did not write the classic "get the instance" code by hand.',
  },
  {
    id: 'factory',
    name: 'Factory Method',
    kind: 'creational',
    usage:
      'You ask for a tool by name, such as "merge" or "compress", and a factory hands back the right one, ready to use. Adding a new tool means adding one new piece, without touching the existing ones.',
    during: 'Getting the tool ready, for every job and every pipeline step.',
    participants: [
      { name: 'OperationFactory', role: 'The factory you ask' },
      { name: 'OperationProvider', role: "What each tool's maker must offer" },
      { name: 'MergeOperationProvider (and one per tool)', role: 'The maker of one tool' },
      { name: 'PdfOperation', role: 'The finished tool' },
    ],
    files: [
      'domain/operation/factory/OperationFactory.java',
      'domain/operation/factory/OperationProvider.java',
      'domain/operation/factory/MergeOperationProvider.java',
    ],
  },
  {
    id: 'builder',
    name: 'Builder',
    kind: 'creational',
    usage:
      'A pipeline is put together one step at a time: first rotate, then watermark, then compress. Only at the end does the builder check that the steps fit together and produce the finished pipeline.',
    during: 'Submitting a pipeline.',
    participants: [
      { name: 'PipelineBuilder', role: 'Collects the steps and builds the pipeline' },
      { name: 'PipelineFactory', role: 'Gives each request a fresh builder' },
      { name: 'PipelineOperation', role: 'The finished pipeline' },
    ],
    files: [
      'domain/pipeline/PipelineBuilder.java',
      'domain/pipeline/PipelineFactory.java',
      'domain/pipeline/Pipeline.java',
    ],
  },
  {
    id: 'prototype',
    name: 'Prototype',
    kind: 'creational',
    usage:
      'When you re-run a job, the app takes a copy of the saved request (same tool, same files, same settings) instead of asking you to set everything up again.',
    during: 'Re-running a job from History.',
    participants: [
      { name: 'Job', role: 'The saved original' },
      { name: 'CommandSpec', role: 'The copyable description of the request' },
    ],
    files: ['domain/command/CommandSpec.java', 'application/PdfFacade.java'],
    caveat:
      'Closest fit. The copying is real, but it is not the textbook version with a clone method, and passwords are left out of the copy on purpose.',
  },
  {
    id: 'flyweight',
    name: 'Flyweight',
    kind: 'structural',
    usage:
      'Options like "heavy compression" or "diagonal watermark" are small ready-made helpers. The app makes each one once and every job borrows the same one, instead of making a fresh copy each time.',
    during: 'Getting the compress, watermark, page-number and image tools ready.',
    participants: [
      {
        name: 'CompressOperationProvider (and its siblings)',
        role: 'Keeps the shared helpers and hands them out',
      },
      { name: 'CompressionStrategy implementations', role: 'The shared helpers themselves' },
    ],
    files: [
      'domain/operation/factory/CompressOperationProvider.java',
      'domain/operation/strategy/HeavyCompression.java',
    ],
    caveat:
      'Closest fit. The sharing is real (the demo shows the same object id on every run), but it is done to keep things simple, not mainly to save memory.',
  },
  {
    id: 'adapter',
    name: 'Adapter',
    kind: 'structural',
    usage:
      "The app talks to PDFs through its own simple list of actions: load, save, rotate and so on. One class translates those actions into the PDF library's calls, so the library could be replaced without touching anything else. File storage works the same way, whether files sit on disk or in MinIO.",
    during: 'Reading and saving PDFs while a tool runs.',
    participants: [
      { name: 'PdfEngine', role: 'Our own simple list of PDF actions' },
      { name: 'PdfBoxEngine', role: 'The translator' },
      { name: 'Apache PDFBox', role: 'The PDF library being translated to' },
      { name: 'FileStorage', role: 'Our own simple list of file actions' },
      { name: 'LocalFileStorage / MinioFileStorage', role: 'Translators for disk and MinIO' },
    ],
    files: [
      'infrastructure/pdf/PdfEngine.java',
      'infrastructure/pdf/PdfBoxEngine.java',
      'infrastructure/storage/MinioFileStorage.java',
    ],
  },
  {
    id: 'decorator',
    name: 'Decorator',
    kind: 'structural',
    usage:
      'Logging, timing and retrying are wrapped around every tool like layers around a core. Each layer does its extra job and then passes the work inward, so these extras never have to be written into any tool.',
    during: 'Running the tool: the call passes through each layer on the way in.',
    participants: [
      { name: 'OperationDecorator', role: 'What every layer has in common' },
      { name: 'LoggingOperationDecorator', role: 'The layer that writes to the log' },
      { name: 'TimingOperationDecorator', role: 'The layer that measures the time' },
      { name: 'RetryOperationDecorator', role: 'The layer that tries again after a hiccup' },
      { name: 'DecoratorChain', role: 'Stacks the layers in the configured order' },
    ],
    files: [
      'domain/decorator/OperationDecorator.java',
      'domain/decorator/DecoratorChain.java',
      'domain/decorator/TimingOperationDecorator.java',
    ],
  },
  {
    id: 'composite',
    name: 'Composite',
    kind: 'structural',
    usage:
      'A pipeline is treated as just another tool. Because it looks the same from the outside as a single tool, the app runs a three-step pipeline exactly the way it runs one step.',
    during: 'Running a pipeline: each step is called the same way.',
    participants: [
      { name: 'PdfOperation', role: 'What every tool, big or small, looks like from outside' },
      { name: 'PipelineOperation', role: 'A tool made of other tools' },
      { name: 'MergeOperation, RotateOperation, …', role: 'The single tools inside' },
    ],
    files: ['domain/pipeline/PipelineOperation.java', 'domain/operation/PdfOperation.java'],
  },
  {
    id: 'bridge',
    name: 'Bridge',
    kind: 'structural',
    usage:
      'Each tool decides what to do (merge, rotate, compress), but the actual PDF work goes to a separate PDF engine. Tools and engine are built separately, so either one can change without the other.',
    during: 'Running the tool.',
    participants: [
      { name: 'AbstractPdfOperation', role: 'The common base of all tools' },
      { name: 'MergeOperation, RotateOperation, …', role: 'The individual tools' },
      { name: 'PdfEngine', role: "The engine's list of actions" },
      { name: 'PdfBoxEngine', role: 'The real engine' },
    ],
    files: ['domain/operation/AbstractPdfOperation.java', 'infrastructure/pdf/PdfEngine.java'],
    caveat:
      'Closest fit. This is the same PdfEngine seen from the other side: the Adapter translates for it, while the tools simply rely on it.',
  },
  {
    id: 'facade',
    name: 'Facade',
    kind: 'structural',
    usage:
      'The web layer calls one simple method, like submitJob, and this front-desk class handles everything behind it: checking the request, building the tool, saving the job and starting it.',
    during: 'Every submit, pipeline and re-run request.',
    participants: [
      { name: 'PdfFacade', role: 'The front desk' },
      { name: 'OperationFactory, JobService, JobExecutor, …', role: 'The parts it coordinates' },
    ],
    files: ['application/PdfFacade.java', 'api/JobController.java'],
  },
  {
    id: 'strategy',
    name: 'Strategy',
    kind: 'behavioral',
    usage:
      'Choices like compression level, watermark position, page-number style, split mode and image format are each a separate, swappable method picked at run time. A tool just says "use whichever was chosen", so it holds no long if/else.',
    during: "Inside the tool's own step, when it does the chosen version of the work.",
    participants: [
      { name: 'CompressionStrategy', role: 'What every compression method offers' },
      { name: 'Light / Medium / HeavyCompression', role: 'The interchangeable methods' },
      { name: 'CompressOperation', role: 'The tool that uses whichever is chosen' },
    ],
    files: [
      'domain/operation/strategy/CompressionStrategy.java',
      'domain/operation/CompressOperation.java',
      'domain/operation/strategy/WatermarkPositionStrategy.java',
    ],
  },
  {
    id: 'command',
    name: 'Command',
    kind: 'behavioral',
    usage:
      'Your request becomes an object of its own. That lets the app put it in a queue, run it on a background worker, cancel it by id, and save it with the job so it can be re-run later.',
    during: 'Submitting a job and running it on a background worker.',
    participants: [
      { name: 'OperationCommand', role: 'The request, packaged as an object' },
      { name: 'JobExecutor', role: 'The runner that queues and starts it' },
      { name: 'PdfOperation', role: 'The tool that does the work' },
      { name: 'PdfFacade', role: 'Creates the request' },
    ],
    files: [
      'domain/command/OperationCommand.java',
      'domain/command/JobExecutor.java',
      'domain/command/CommandSpec.java',
    ],
  },
  {
    id: 'template-method',
    name: 'Template Method',
    kind: 'behavioral',
    usage:
      'Every tool follows the same recipe: check the files, load them, do its own work, save the result, clean up. Only the "own work" step differs, so no tool can forget to close a file.',
    during: 'Running the tool.',
    participants: [
      { name: 'AbstractPdfOperation.apply()', role: 'The fixed recipe' },
      { name: 'process()', role: 'The one step each tool fills in' },
      { name: 'validateInputs(), load(), save()', role: 'Steps a tool may adjust' },
      { name: 'MergeOperation, RotateOperation, …', role: 'The tools that follow the recipe' },
    ],
    files: ['domain/operation/AbstractPdfOperation.java', 'domain/operation/MergeOperation.java'],
  },
  {
    id: 'state',
    name: 'State',
    kind: 'behavioral',
    usage:
      'A job is queued, processing, completed, failed or cancelled. Each of those is its own small object that knows what is allowed next, so, for example, a finished job cannot be cancelled.',
    during: "The job's whole life, from queued to finished.",
    participants: [
      { name: 'Job', role: 'The job itself' },
      { name: 'JobState', role: 'What every state offers' },
      { name: 'QueuedState, ProcessingState, CompletedState, …', role: 'One object per state' },
    ],
    files: [
      'domain/job/Job.java',
      'domain/job/QueuedState.java',
      'domain/job/ProcessingState.java',
    ],
  },
  {
    id: 'observer',
    name: 'Observer',
    kind: 'behavioral',
    usage:
      'When something happens to a job (it starts, it finishes), the app announces it to anyone who signed up to listen: the live progress feed, the history record and the usage counters. The part that runs jobs never needs to know who is listening.',
    during: 'Reporting progress back, all the way to your browser.',
    participants: [
      { name: 'SimpleJobEventPublisher', role: 'The announcer' },
      { name: 'JobEventListener', role: 'What every listener offers' },
      { name: 'SseJobEventListener, JobHistoryListener, MetricsListener', role: 'The listeners' },
      { name: 'useJobEvents (browser)', role: 'The listener in your browser' },
    ],
    files: [
      'domain/event/SimpleJobEventPublisher.java',
      'domain/event/JobEventListener.java',
      'api/sse/SseJobEventListener.java',
    ],
  },
];

const BY_ID = new Map(PATTERNS.map((pattern) => [pattern.id, pattern]));

export function findPattern(id: string): PatternInfo | undefined {
  return BY_ID.get(id);
}

export function patternsOfKind(kind: PatternKind): PatternInfo[] {
  return PATTERNS.filter((pattern) => pattern.kind === kind);
}
