package dev.casebase.importer.command;

import org.springframework.boot.ApplicationArguments;

public interface Command {

    String name();

    String usage();

    void run(ApplicationArguments args) throws Exception;

    static String required(ApplicationArguments args, String option) {
        String value = optional(args, option, null);
        if (value == null) {
            throw new IllegalArgumentException("Missing --" + option);
        }
        return value;
    }

    static String optional(ApplicationArguments args, String option, String fallback) {
        return args.containsOption(option) && !args.getOptionValues(option).isEmpty()
            ? args.getOptionValues(option).getLast() : fallback;
    }
}
