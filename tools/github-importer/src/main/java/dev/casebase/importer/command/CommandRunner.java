package dev.casebase.importer.command;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.ExitCodeGenerator;
import org.springframework.stereotype.Component;

@Component
public class CommandRunner implements ApplicationRunner, ExitCodeGenerator {

    private static final Logger log = LoggerFactory.getLogger(CommandRunner.class);

    private final List<Command> commands;
    private int exitCode;

    public CommandRunner(List<Command> commands) {
        this.commands = commands;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        String name = args.getNonOptionArgs().isEmpty() ? "" : args.getNonOptionArgs().getFirst();
        Command command = commands.stream().filter(c -> c.name().equals(name)).findFirst().orElse(null);
        if (command == null) {
            log.error("Usage:\n{}", String.join("\n", commands.stream().map(c -> "  " + c.name() + " " + c.usage()).toList()));
            exitCode = 2;
            return;
        }
        try {
            command.run(args);
        } catch (IllegalArgumentException e) {
            log.error("{}\nUsage: {} {}", e.getMessage(), command.name(), command.usage());
            exitCode = 2;
        }
    }

    @Override
    public int getExitCode() {
        return exitCode;
    }
}
