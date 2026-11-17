package dev.streamflix.advisor;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class AdvisorRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdvisorRunner.class);

    private final StartupWorkflow workflow;
    private final ReportWriter writer;
    private final AdvisorProperties properties;

    public AdvisorRunner(StartupWorkflow workflow, ReportWriter writer, AdvisorProperties properties) {
        this.workflow = workflow;
        this.writer = writer;
        this.properties = properties;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        String report = writer.render(workflow.run());
        writer.write(properties.report(), report);
        log.info("Relatório gravado em {}", properties.report().toAbsolutePath());
        System.out.println(report);
    }
}
