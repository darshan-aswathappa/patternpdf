package edu.neu.patternpdf.domain.event;

import edu.neu.patternpdf.domain.event.JobEvent.JobProgress;
import edu.neu.patternpdf.domain.job.JobService;
import org.springframework.stereotype.Component;

/**
 * Pattern: Observer - Role: ConcreteObserver
 * Why: Writes progress and the current pipeline step to the job row, so polling
 * clients and the history page
 * see them. Lifecycle changes (start, complete, fail) stay in
 * {@link JobService} and its State objects, because
 * they must succeed before anyone is told about them; this observer only
 * records what happened along the way.
 */
@Component
public class JobHistoryListener implements JobEventListener {

    private final JobService jobs;

    public JobHistoryListener(JobService jobs) {
        this.jobs = jobs;
    }

    @Override
    public void onEvent(JobEvent event) {
        if (event instanceof JobProgress progress) {
            jobs.reportProgress(progress.jobId(), progress.percent(), progress.step(), progress.totalSteps(),
                    progress.stepType());
        }
    }
}
