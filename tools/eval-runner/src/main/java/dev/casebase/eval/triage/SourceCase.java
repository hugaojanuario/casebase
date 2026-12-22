package dev.casebase.eval.triage;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import tools.jackson.databind.json.JsonMapper;

/** The downloaded issue: the question comes from the symptom, and the solution is only shown to the judge. */
public record SourceCase(String externalRef, String title, String symptom, String solution) {

    public static Map<String, SourceCase> read(String files, JsonMapper json) {
        return Arrays.stream(files.split(",")).flatMap(f -> lines(Path.of(f)))
            .map(l -> json.readValue(l, SourceCase.class))
            .collect(Collectors.toMap(SourceCase::externalRef, Function.identity(), (a, b) -> a));
    }

    private static Stream<String> lines(Path file) {
        try {
            return Files.readAllLines(file).stream();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
