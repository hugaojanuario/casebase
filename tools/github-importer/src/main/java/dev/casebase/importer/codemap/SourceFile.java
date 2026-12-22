package dev.casebase.importer.codemap;

import java.util.List;

public record SourceFile(String path, String language, List<String> symbols, String summary) {
}
