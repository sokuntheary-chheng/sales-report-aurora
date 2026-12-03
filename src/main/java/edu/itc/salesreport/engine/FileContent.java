package edu.itc.salesreport.engine;

import java.nio.file.Path;
import java.util.List;

/**
 * The lines of one file after the I/O step, before the CPU step.
 * {@link #POISON} is the end-of-work marker of the producer-consumer engine;
 * it is compared with {@code ==}.
 */
public record FileContent(Path file, List<String> lines) {

    public static final FileContent POISON = new FileContent(null, List.of());
}
